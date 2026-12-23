package id.rizki.productmanagement.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Email is required.")
        @Email(message = "Email must be valid.")
        @Size(max = 254, message = "Email must use 254 characters or fewer.") String email,
        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 64, message = "Password must use 8 to 64 characters.") String password) {
}
