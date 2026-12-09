package com.example.authservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(

        @Schema(example = "john_smith01")
        @NotBlank(message = "Username is required")
        @Size(min = 8, max = 50, message = "Username must be between 8 and 50 characters")
        @Pattern(regexp = "^[A-Za-z0-9._-]*$",
                message = "Username can contain only letters, digits, '.', '_' and '-'")
        String username,

        // As per the requirement the email must contain both '@' and '_'
        @Schema(example = "john_smith@example.com")
        @NotBlank(message = "Email is required")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        @Pattern(regexp = "^(?=.*_)[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                message = "Email must be a valid address containing '@' and '_'")
        String email,

        @Schema(example = "Secret@123")
        @NotBlank(message = "Password is required")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S{8,12}$",
                message = "Password must be 8 to 12 characters with at least one uppercase letter, "
                        + "one lowercase letter, one number and one special character")
        String password,

        @Schema(example = "Standard User", allowableValues = {"Standard User", "Administrator"})
        @NotBlank(message = "User type is required")
        @Pattern(regexp = "^(Standard User|Administrator)$",
                message = "User type must be either 'Standard User' or 'Administrator'")
        String userType
) {
}
