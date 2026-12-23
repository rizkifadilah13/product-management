package id.rizki.productmanagement.product;

import id.rizki.productmanagement.common.ApiException;
import id.rizki.productmanagement.common.GlobalExceptionHandler;
import id.rizki.productmanagement.product.controller.ProductController;
import id.rizki.productmanagement.product.dto.ProductRequest;
import id.rizki.productmanagement.product.dto.ProductResponse;
import id.rizki.productmanagement.product.service.ProductService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService productService;
    private MockMvc mockMvc;
    private final ProductResponse product = new ProductResponse(1, "Keyboard", "USB keyboard",
            new BigDecimal("250.50"), "2026-12-22T00:00:00Z");
    private static final String VALID_REQUEST = """
            {"name":"Keyboard","description":"USB keyboard","price":250.50}
            """;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProductController(productService))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void listReturnsProducts() throws Exception {
        when(productService.search(null, null, null)).thenReturn(List.of(product));
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Keyboard"));
    }

    @Test
    void searchPassesFiltersToService() throws Exception {
        when(productService.search("key", new BigDecimal("100"), new BigDecimal("300"))).thenReturn(List.of(product));
        mockMvc.perform(get("/api/products").param("name", "key").param("minPrice", "100").param("maxPrice", "300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        verify(productService).search("key", new BigDecimal("100"), new BigDecimal("300"));
    }

    @Test
    void detailReturnsProduct() throws Exception {
        when(productService.getById(1)).thenReturn(product);
        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void missingProductReturnsNotFound() throws Exception {
        when(productService.getById(99)).thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Product not found."));
        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product not found."));
    }

    @Test
    void createReturnsCreatedAndLocation() throws Exception {
        when(productService.create(any())).thenReturn(product);
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/products/1"))
                .andExpect(jsonPath("$.price").value(250.50));
        verify(productService).create(new ProductRequest("Keyboard", "USB keyboard", new BigDecimal("250.50")));
    }

    @Test
    void updateReturnsProduct() throws Exception {
        when(productService.update(eq(1), any())).thenReturn(product);
        mockMvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Keyboard"));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(productService).delete(1);
    }

    @Test
    void createRejectsBlankNameAndZeroPrice() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" ","price":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists());
        verifyNoInteractions(productService);
    }

    @Test
    void updateRejectsPriceWithTooManyDecimals() throws Exception {
        mockMvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Keyboard","price":1.234}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.price").exists());
        verifyNoInteractions(productService);
    }

    @Test
    void invalidPriceFilterReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/products").param("minPrice", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(productService);
    }

    @Test
    void unsupportedMethodReturnsMethodNotAllowed() throws Exception {
        mockMvc.perform(patch("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void textBodyReturnsUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.TEXT_PLAIN).content(VALID_REQUEST))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void unexpectedErrorDoesNotExposeInternalDetails() throws Exception {
        when(productService.getById(1)).thenThrow(new IllegalStateException("private database details"));
        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again later."))
                .andExpect(jsonPath("$.exception").doesNotExist())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }
}
