package com.example.authservice.dto;

public record LoginResponse(
        String message,
        String token,
        String tokenType,
        long expiresInSeconds,
        String username,
        String userType
) {
}
