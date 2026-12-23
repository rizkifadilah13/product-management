package id.rizki.productmanagement.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Email is required.")
        @Email(message = "Email must be valid.")
        @Size(max = 254, message = "Email must use 254 characters or fewer.") String email,
        @NotBlank(message = "Password is required.")
        @Size(max = 64, message = "Password must use 64 characters or fewer.") String password) {
}
