package id.rizki.productmanagement.product.dto;

import id.rizki.productmanagement.product.entity.Product;
import java.math.BigDecimal;

public record ProductResponse(Integer id, String name, String description, BigDecimal price, String createdAt) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                product.getPrice(), product.getCreatedAt().toInstant().toString());
    }
}
