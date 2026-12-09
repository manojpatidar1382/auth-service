package com.example.authservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SignupResponse(
        String message,
        String username,
        String userType,
        String country,
        String otp
) {
}
