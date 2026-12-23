package id.rizki.productmanagement;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import id.rizki.productmanagement.auth.repository.UserRepository;
import id.rizki.productmanagement.product.repository.ProductRepository;
import id.rizki.productmanagement.product.dto.ProductResponse;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:api-tests;DB_CLOSE_DELAY=-1",
        "app.jwt.secret=test-signing-key-that-is-long-enough-12345"
})
class ApiIntegrationTest {

    private static final String SECRET = "test-signing-key-that-is-long-enough-12345";
    private static final String ACCOUNT = """
            {"email":"user@example.com","password":"password123"}
            """;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @LocalServerPort
    private int port;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void clearDatabase() {
        // Each test starts with its own empty data. No local database file is used.
        productRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void healthIsPublicAndProductsRequireLogin() throws Exception {
        assertEquals(200, send("GET", "/api/health", null, null).statusCode());
        var response = send("GET", "/api/products", null, null);
        assertEquals(401, response.statusCode());
        assertEquals(401, json(response).get("status").asInt());
        assertEquals("Bearer", response.headers().firstValue("WWW-Authenticate").orElseThrow());
        assertEquals("/api/products", json(response).get("path").asText());
        assertEquals(401, send("POST", "/api/products", "{}", null).statusCode());
        assertEquals(401, send("PUT", "/api/products/1", "{}", null).statusCode());
        assertEquals(401, send("DELETE", "/api/products/1", null, null).statusCode());
    }

    @Test
    void registerAndLoginDoNotExposePassword() throws Exception {
        var register = send("POST", "/api/auth/register", ACCOUNT, null);
        assertEquals(201, register.statusCode());
        assertFalse(register.body().contains("password"));
        var storedUser = userRepository.findByEmail("user@example.com").orElseThrow();
        assertNotEquals("password123", storedUser.getPasswordHash());
        assertTrue(storedUser.getPasswordHash().startsWith("$2"));

        var login = send("POST", "/api/auth/login", ACCOUNT, null);
        assertEquals(200, login.statusCode());
        assertEquals("Bearer", json(login).get("tokenType").asText());
        assertEquals(1800, json(login).get("expiresIn").asInt());
        assertEquals(200, send("GET", "/api/products", null, json(login).get("accessToken").asText()).statusCode());
    }

    @Test
    void duplicateEmailIsCaseInsensitive() throws Exception {
        assertEquals(201, send("POST", "/api/auth/register", ACCOUNT, null).statusCode());
        var duplicate = send("POST", "/api/auth/register", """
                {"email":"USER@EXAMPLE.COM","password":"password123"}
                """, null);
        assertEquals(409, duplicate.statusCode());
        assertEquals(1, userRepository.count());
    }

    @Test
    void wrongPasswordAndUnknownEmailReturnUnauthorized() throws Exception {
        send("POST", "/api/auth/register", ACCOUNT, null);
        var wrong = send("POST", "/api/auth/login", """
                {"email":"user@example.com","password":"incorrect"}
                """, null);
        var unknown = send("POST", "/api/auth/login", """
                {"email":"unknown@example.com","password":"incorrect"}
                """, null);
        assertEquals(401, wrong.statusCode());
        assertEquals(401, unknown.statusCode());
        assertEquals(json(wrong).get("message"), json(unknown).get("message"));
    }

    @Test
    void crudKeepsExactPriceAndCreationTime() throws Exception {
        String token = registerAndLogin();
        var created = send("POST", "/api/products", """
                {"name":" Keyboard ","description":" USB keyboard ","price":1234567890.12}
                """, token);
        assertEquals(201, created.statusCode());
        JsonNode product = json(created);
        int id = product.get("id").asInt();
        String createdAt = product.get("createdAt").asText();
        assertEquals("Keyboard", product.get("name").asText());
        assertEquals("USB keyboard", product.get("description").asText());
        ProductResponse createdProduct = objectMapper.readValue(created.body(), ProductResponse.class);
        assertEquals(new BigDecimal("1234567890.12"), createdProduct.price());
        assertEquals("/api/products/" + id, created.headers().firstValue("Location").orElseThrow());
        Instant.parse(createdAt);

        var detail = send("GET", "/api/products/" + id, null, token);
        assertEquals(200, detail.statusCode());
        assertEquals(createdProduct.price(), objectMapper.readValue(detail.body(), ProductResponse.class).price());
        assertEquals(createdAt, json(detail).get("createdAt").asText());

        var updated = send("PUT", "/api/products/" + id, """
                {"name":"New keyboard","description":"Updated","price":19.99}
                """, token);
        assertEquals(200, updated.statusCode());
        assertEquals("New keyboard", json(updated).get("name").asText());
        assertEquals(createdAt, json(updated).get("createdAt").asText());
        assertEquals(createdAt, json(send("GET", "/api/products/" + id, null, token)).get("createdAt").asText());
        assertEquals(1, json(send("GET", "/api/products", null, token)).size());

        var deleted = send("DELETE", "/api/products/" + id, null, token);
        assertEquals(204, deleted.statusCode());
        assertEquals("", deleted.body());
        assertEquals(404, send("GET", "/api/products/" + id, null, token).statusCode());
        assertEquals(0, productRepository.count());
    }

    @Test
    void filtersCanBeUsedAloneOrTogether() throws Exception {
        String token = registerAndLogin();
        createProduct(token, "Keyboard", "10.00");
        createProduct(token, "KEYBOARD Pro", "20.00");
        createProduct(token, "Mouse", "30.00");
        assertEquals(2, json(send("GET", "/api/products?name=keyBOARD", null, token)).size());
        assertEquals(2, json(send("GET", "/api/products?minPrice=20", null, token)).size());
        assertEquals(2, json(send("GET", "/api/products?maxPrice=20", null, token)).size());
        var combined = send("GET", "/api/products?name=keyboard&minPrice=20&maxPrice=20", null, token);
        assertEquals(200, combined.statusCode());
        assertEquals(1, json(combined).size());
        assertEquals("KEYBOARD Pro", json(combined).get(0).get("name").asText());
        assertEquals(0, json(send("GET", "/api/products?name=missing", null, token)).size());
    }

    @Test
    void searchTreatsWildcardCharactersAsText() throws Exception {
        String token = registerAndLogin();
        createProduct(token, "100% Cotton", "10.00");
        createProduct(token, "USB_Cable", "20.00");
        createProduct(token, "Mouse", "30.00");
        assertEquals(1, json(send("GET", "/api/products?name=%25", null, token)).size());
        assertEquals(1, json(send("GET", "/api/products?name=_", null, token)).size());
    }

    @Test
    void invalidInputAndPriceRangesReturnBadRequest() throws Exception {
        String token = registerAndLogin();
        var invalid = send("POST", "/api/products", """
                {"name":"","price":-1}
                """, token);
        assertEquals(400, invalid.statusCode());
        assertTrue(json(invalid).get("errors").has("name"));
        assertTrue(json(invalid).get("errors").has("price"));
        assertEquals(400, send("POST", "/api/products", "{\"name\":\"Mouse\"}", token).statusCode());
        assertEquals(400, send("POST", "/api/products", "{\"name\":\"Mouse\",\"price\":1.001}", token).statusCode());
        assertEquals(400, send("POST", "/api/products", "{\"name\":\"Mouse\",\"price\":10000000000}", token).statusCode());
        assertEquals(400, send("GET", "/api/products?minPrice=20&maxPrice=10", null, token).statusCode());
        assertEquals(400, send("GET", "/api/products?maxPrice=-1", null, token).statusCode());
        assertEquals(400, send("GET", "/api/products?minPrice=abc", null, token).statusCode());
        assertEquals(400, send("GET", "/api/products/0", null, token).statusCode());
        assertEquals(0, productRepository.count());
    }

    @Test
    void clientCannotSetIdOrCreationTime() throws Exception {
        String token = registerAndLogin();
        var response = send("POST", "/api/products", """
                {"id":99,"name":"Mouse","price":10,"createdAt":"2000-01-01T00:00:00Z"}
                """, token);
        assertEquals(400, response.statusCode());
        assertEquals(0, productRepository.count());
    }

    @Test
    void badExpiredAndDeletedUserTokensAreRejected() throws Exception {
        String token = registerAndLogin();
        int userId = userRepository.findByEmail("user@example.com").orElseThrow().getId();
        assertEquals(401, send("GET", "/api/products", null, "invalid-token").statusCode());
        String expired = JWT.create().withIssuer("product-management").withSubject(Integer.toString(userId))
                .withExpiresAt(Instant.now().minusSeconds(60)).sign(Algorithm.HMAC256(SECRET));
        assertEquals(401, send("GET", "/api/products", null, expired).statusCode());
        String wrongSignature = JWT.create().withIssuer("product-management").withSubject(Integer.toString(userId))
                .withExpiresAt(Instant.now().plusSeconds(60)).sign(Algorithm.HMAC256("wrong-key"));
        assertEquals(401, send("GET", "/api/products", null, wrongSignature).statusCode());
        userRepository.deleteAll();
        assertEquals(401, send("GET", "/api/products", null, token).statusCode());
    }

    @Test
    void anotherLoggedInUserCanManageSharedProducts() throws Exception {
        String firstToken = registerAndLogin();
        int id = createProduct(firstToken, "Mouse", "10.00");
        String account = "{\"email\":\"second@example.com\",\"password\":\"password123\"}";
        assertEquals(201, send("POST", "/api/auth/register", account, null).statusCode());
        String secondToken = json(send("POST", "/api/auth/login", account, null)).get("accessToken").asText();
        assertEquals(200, send("PUT", "/api/products/" + id,
                "{\"name\":\"Updated mouse\",\"price\":12}", secondToken).statusCode());
        assertEquals(204, send("DELETE", "/api/products/" + id, null, secondToken).statusCode());
    }

    @Test
    void allowedCorsPreflightDoesNotRequireToken() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + "/api/products"))
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization,content-type")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertEquals("http://localhost:5173", response.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
    }

    @Test
    void log4j2IsTheActiveLoggingBackend() {
        assertEquals("org.apache.logging.log4j.core.LoggerContext",
                org.apache.logging.log4j.LogManager.getContext(false).getClass().getName());
    }

    @Test
    void authorizationSchemeIsCaseInsensitiveAndBasicIsRejected() throws Exception {
        String token = registerAndLogin();
        HttpRequest bearer = HttpRequest.newBuilder(URI.create(baseUrl() + "/api/products"))
                .header("Authorization", "bearer " + token).GET().build();
        assertEquals(200, client.send(bearer, HttpResponse.BodyHandlers.ofString()).statusCode());
        HttpRequest basic = HttpRequest.newBuilder(URI.create(baseUrl() + "/api/products"))
                .header("Authorization", "Basic invalid").GET().build();
        assertEquals(401, client.send(basic, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    private String registerAndLogin() throws Exception {
        assertEquals(201, send("POST", "/api/auth/register", ACCOUNT, null).statusCode());
        var login = send("POST", "/api/auth/login", ACCOUNT, null);
        assertEquals(200, login.statusCode());
        return json(login).get("accessToken").asText();
    }

    private int createProduct(String token, String name, String price) throws Exception {
        String body = "{\"name\":\"" + name + "\",\"price\":" + price + "}";
        var response = send("POST", "/api/products", body, token);
        assertEquals(201, response.statusCode());
        return json(response).get("id").asInt();
    }

    private HttpResponse<String> send(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl() + path))
                .timeout(Duration.ofSeconds(10)).header("Accept", "application/json");
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> response) {
        return objectMapper.readTree(response.body());
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + port;
    }
}
