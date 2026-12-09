package com.example.authservice.controller;

import com.example.authservice.dto.MessageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Access is restricted to the ADMINISTRATOR role in SecurityConfig.
 */
@RestController
@RequestMapping("/api/settings")
@Tag(name = "Settings")
@SecurityRequirement(name = "bearerAuth")
public class SettingsController {

    @GetMapping
    @Operation(summary = "Settings, accessible only to Administrators")
    @ApiResponse(responseCode = "200", description = "Settings accessed")
    @ApiResponse(responseCode = "403", description = "User is not an Administrator")
    public MessageResponse settings(@AuthenticationPrincipal UserDetails user) {
        return new MessageResponse("Welcome to Settings, " + user.getUsername());
    }
}
