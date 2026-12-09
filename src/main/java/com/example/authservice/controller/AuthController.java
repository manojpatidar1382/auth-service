package com.example.authservice.controller;

import com.example.authservice.dto.ErrorResponse;
import com.example.authservice.dto.LoginRequest;
import com.example.authservice.dto.LoginResponse;
import com.example.authservice.dto.MessageResponse;
import com.example.authservice.dto.ResendOtpRequest;
import com.example.authservice.dto.SignupRequest;
import com.example.authservice.dto.SignupResponse;
import com.example.authservice.dto.VerifyOtpRequest;
import com.example.authservice.security.JwtAuthFilter;
import com.example.authservice.service.AuthService;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Sign-up, OTP verification, login and logout")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user",
            description = "Sign-up is rejected for users located in restricted countries. "
                    + "An OTP is generated which must be verified before login.")
    @ApiResponse(responseCode = "201", description = "User registered, OTP generated")
    @ApiResponse(responseCode = "400", description = "Validation failed",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "Sign-up not allowed from the user's country",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Username or email already exists",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public SignupResponse signup(@Valid @RequestBody SignupRequest request, HttpServletRequest httpRequest) {
        return authService.signup(request, httpRequest);
    }

    @PostMapping("/verify-otp")
    @Operation(summary = "Verify the OTP received after sign-up")
    @ApiResponse(responseCode = "200", description = "Account verified")
    @ApiResponse(responseCode = "400", description = "Invalid or expired OTP",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public MessageResponse verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return authService.verifyOtp(request);
    }

    @PostMapping("/resend-otp")
    @Operation(summary = "Generate a new OTP for an unverified account")
    public SignupResponse resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        return authService.resendOtp(request.username());
    }

    @PostMapping("/login")
    @Operation(summary = "Login and receive a JWT",
            description = "Use the returned token as 'Authorization: Bearer <token>' for the secured endpoints.")
    @ApiResponse(responseCode = "200", description = "Login successful")
    @ApiResponse(responseCode = "401", description = "Login Failed",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "Account not verified yet",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Logout", description = "Invalidates the current token. It cannot be used for any endpoint afterwards.")
    @ApiResponse(responseCode = "200", description = "<Username> Logged Out")
    @ApiResponse(responseCode = "401", description = "Missing, invalid or already logged out token",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public MessageResponse logout(@RequestAttribute(JwtAuthFilter.TOKEN_CLAIMS_ATTRIBUTE) Claims claims) {
        return authService.logout(claims);
    }
}
