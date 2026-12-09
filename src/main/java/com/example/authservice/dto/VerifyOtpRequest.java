package com.example.authservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerifyOtpRequest(

        @Schema(example = "john_smith01")
        @NotBlank(message = "Username is required")
        @Size(max = 50)
        String username,

        @Schema(example = "482913")
        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^\\d{4,8}$", message = "OTP must contain only digits")
        String otp
) {
}
