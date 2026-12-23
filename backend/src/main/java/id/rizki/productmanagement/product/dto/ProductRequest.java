package id.rizki.productmanagement.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Name is required.")
        @Size(max = 120, message = "Name must use 120 characters or fewer.") String name,
        @Size(max = 2000, message = "Description must use 2000 characters or fewer.") String description,
        @NotNull(message = "Price is required.")
        @DecimalMin(value = "0.01", message = "Price must be at least 0.01.")
        @Digits(integer = 10, fraction = 2, message = "Price must use at most 10 whole digits and 2 decimal places.")
        BigDecimal price) {
}
