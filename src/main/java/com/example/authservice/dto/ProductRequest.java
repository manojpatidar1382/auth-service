package com.example.authservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(

        @Schema(example = "Wireless Mouse")
        @NotBlank(message = "Product name is required")
        @Size(max = 100, message = "Product name must not exceed 100 characters")
        String name,

        @Schema(example = "2.4 GHz wireless mouse with USB receiver")
        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        @Schema(example = "Electronics")
        @Size(max = 50, message = "Category must not exceed 50 characters")
        String category,

        @Schema(example = "799.00")
        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Price can have at most 10 digits and 2 decimals")
        BigDecimal price,

        @Schema(example = "25")
        @NotNull(message = "Quantity is required")
        @Min(value = 0, message = "Quantity cannot be negative")
        @Max(value = 1_000_000, message = "Quantity is too large")
        Integer quantity
) {
}
