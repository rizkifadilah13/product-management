package id.rizki.productmanagement.product.service;

import id.rizki.productmanagement.common.ApiException;
import id.rizki.productmanagement.product.dto.ProductRequest;
import id.rizki.productmanagement.product.dto.ProductResponse;
import id.rizki.productmanagement.product.entity.Product;
import id.rizki.productmanagement.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final Logger log = LogManager.getLogger(ProductService.class);
    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(String name, BigDecimal minPrice, BigDecimal maxPrice) {
        if ((minPrice != null && minPrice.signum() < 0) || (maxPrice != null && maxPrice.signum() < 0)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Price filters cannot be negative.");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Minimum price cannot be greater than maximum price.");
        }
        String searchName = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        return productRepository.search(searchName, minPrice, maxPrice).stream()
                .map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Integer id) {
        return ProductResponse.from(findProduct(id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product(request.name().trim(), cleanDescription(request.description()), request.price());
        product = productRepository.save(product);
        log.info("Product created. productId={}", product.getId());
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse update(Integer id, ProductRequest request) {
        Product product = findProduct(id);
        product.update(request.name().trim(), cleanDescription(request.description()), request.price());
        productRepository.save(product);
        log.info("Product updated. productId={}", product.getId());
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(Integer id) {
        Product product = findProduct(id);
        productRepository.delete(product);
        log.info("Product deleted. productId={}", product.getId());
    }

    private Product findProduct(Integer id) {
        if (id <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Product ID must be positive.");
        }
        return productRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found."));
    }

    private String cleanDescription(String description) {
        return description == null ? null : description.trim();
    }
}
