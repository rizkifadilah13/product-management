package id.rizki.productmanagement.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "test-signing-key-that-is-long-enough-12345";
    private final JwtService jwtService = new JwtService(SECRET);

    @Test
    void createdTokenContainsUserId() {
        assertEquals(12, jwtService.getUserId(jwtService.createToken(12)));
    }

    @Test
    void wrongSignatureIsRejected() {
        String token = JWT.create().withIssuer("product-management").withSubject("12")
                .withExpiresAt(Instant.now().plusSeconds(60)).sign(Algorithm.HMAC256("another-secret"));
        assertThrows(JWTVerificationException.class, () -> jwtService.getUserId(token));
    }

    @Test
    void expiredTokenIsRejected() {
        String token = JWT.create().withIssuer("product-management").withSubject("12")
                .withExpiresAt(Instant.now().minusSeconds(60)).sign(Algorithm.HMAC256(SECRET));
        assertThrows(JWTVerificationException.class, () -> jwtService.getUserId(token));
    }

    @Test
    void tokenWithoutExpiryIsRejected() {
        String token = JWT.create().withIssuer("product-management").withSubject("12").sign(Algorithm.HMAC256(SECRET));
        assertThrows(JWTVerificationException.class, () -> jwtService.getUserId(token));
    }

    @Test
    void blankSecretCreatesWorkingTemporaryKey() {
        JwtService localService = new JwtService("");
        assertEquals(12, localService.getUserId(localService.createToken(12)));
    }

    @Test
    void shortConfiguredSecretIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("short"));
    }
}
