package com.example.authservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(

        @Schema(example = "john_smith01")
        @NotBlank(message = "Username is required")
        @Size(max = 50)
        String username,

        @Schema(example = "Secret@123")
        @NotBlank(message = "Password is required")
        @Size(max = 64)
        String password
) {
}
