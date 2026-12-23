package id.rizki.productmanagement.product;

import id.rizki.productmanagement.common.ApiException;
import id.rizki.productmanagement.product.dto.ProductRequest;
import id.rizki.productmanagement.product.entity.Product;
import id.rizki.productmanagement.product.repository.ProductRepository;
import id.rizki.productmanagement.product.service.ProductService;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;
    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository);
    }

    @Test
    void searchNormalizesName() {
        when(productRepository.search("keyboard", null, null)).thenReturn(List.of());
        assertEquals(List.of(), productService.search("  KEYBOARD  ", null, null));
        verify(productRepository).search("keyboard", null, null);
    }

    @Test
    void searchRejectsReversedPriceRange() {
        ApiException exception = assertThrows(ApiException.class,
                () -> productService.search(null, new BigDecimal("20"), new BigDecimal("10")));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchRejectsNegativePriceFilters() {
        assertThrows(ApiException.class, () -> productService.search(null, new BigDecimal("-1"), null));
        assertThrows(ApiException.class, () -> productService.search(null, null, new BigDecimal("-1")));
        verifyNoInteractions(productRepository);
    }

    @Test
    void searchWithoutFiltersReturnsMappedProducts() {
        Product product = new Product("Mouse", null, new BigDecimal("10.00"));
        when(productRepository.search("", null, null)).thenReturn(List.of(product));
        assertEquals("Mouse", productService.search(null, null, null).getFirst().name());
    }

    @Test
    void createTrimsTextAndSetsCreationTime() {
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var response = productService.create(new ProductRequest(" Mouse ", " USB ", new BigDecimal("10.10")));
        assertEquals("Mouse", response.name());
        assertEquals("USB", response.description());
        assertEquals(new BigDecimal("10.10"), response.price());
        assertNotNull(response.createdAt());
    }

    @Test
    void updateKeepsCreationTime() {
        Product product = new Product("Mouse", null, new BigDecimal("10.00"));
        Date createdAt = product.getCreatedAt();
        when(productRepository.findById(1)).thenReturn(Optional.of(product));
        var response = productService.update(1, new ProductRequest("New mouse", null, new BigDecimal("12.00")));
        assertEquals("New mouse", response.name());
        assertEquals(createdAt.toInstant().toString(), response.createdAt());
        verify(productRepository).save(product);
    }

    @Test
    void deleteRemovesExistingProduct() {
        Product product = new Product("Mouse", null, new BigDecimal("10.00"));
        when(productRepository.findById(1)).thenReturn(Optional.of(product));
        productService.delete(1);
        verify(productRepository).delete(product);
    }

    @Test
    void missingProductReturnsNotFound() {
        when(productRepository.findById(99)).thenReturn(Optional.empty());
        ApiException exception = assertThrows(ApiException.class, () -> productService.getById(99));
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    void nonPositiveIdReturnsBadRequest() {
        ApiException exception = assertThrows(ApiException.class, () -> productService.getById(0));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verifyNoInteractions(productRepository);
    }
}
