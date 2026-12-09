package com.example.authservice.service;

import com.example.authservice.dto.LoginRequest;
import com.example.authservice.dto.LoginResponse;
import com.example.authservice.dto.MessageResponse;
import com.example.authservice.dto.SignupRequest;
import com.example.authservice.dto.SignupResponse;
import com.example.authservice.dto.VerifyOtpRequest;
import com.example.authservice.entity.Role;
import com.example.authservice.entity.User;
import com.example.authservice.exception.AccountNotVerifiedException;
import com.example.authservice.exception.BadRequestException;
import com.example.authservice.exception.InvalidOtpException;
import com.example.authservice.exception.LocationUnavailableException;
import com.example.authservice.exception.SignupNotAllowedException;
import com.example.authservice.exception.UserAlreadyExistsException;
import com.example.authservice.repository.UserRepository;
import com.example.authservice.security.JwtUtil;
import com.example.authservice.security.TokenBlacklist;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final TokenBlacklist tokenBlacklist;
    private final OtpService otpService;
    private final GeoLocationService geoLocationService;

    private final Set<String> blockedCountries;
    private final boolean allowOnLookupFailure;
    private final boolean includeOtpInResponse;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtUtil jwtUtil,
                       TokenBlacklist tokenBlacklist,
                       OtpService otpService,
                       GeoLocationService geoLocationService,
                       @Value("${app.signup.blocked-countries}") String blockedCountries,
                       @Value("${app.geo.allow-on-lookup-failure}") boolean allowOnLookupFailure,
                       @Value("${app.otp.include-in-response}") boolean includeOtpInResponse) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.tokenBlacklist = tokenBlacklist;
        this.otpService = otpService;
        this.geoLocationService = geoLocationService;
        this.blockedCountries = Arrays.stream(blockedCountries.split(","))
                .map(String::trim)
                .map(String::toUpperCase)
                .filter(code -> !code.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        this.allowOnLookupFailure = allowOnLookupFailure;
        this.includeOtpInResponse = includeOtpInResponse;
    }

    @Transactional
    public SignupResponse signup(SignupRequest request, HttpServletRequest httpRequest) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new UserAlreadyExistsException("Username is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new UserAlreadyExistsException("Email is already registered");
        }

        String country = checkSignupCountry(httpRequest);

        User user = User.builder()
                .username(request.username())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.fromLabel(request.userType()))
                .country(country)
                .verified(false)
                .build();
        userRepository.save(user);

        String otp = otpService.generate(user.getUsername());
        log.info("New {} registered: {} ({})", user.getRole().getLabel(), user.getUsername(), country);

        return new SignupResponse(
                "Registration successful. Please verify the OTP to activate your account. "
                        + "OTP is valid for " + otpService.getExpiryMinutes() + " minutes.",
                user.getUsername(),
                user.getRole().getLabel(),
                country,
                includeOtpInResponse ? otp : null);
    }

    @Transactional
    public MessageResponse verifyOtp(VerifyOtpRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new InvalidOtpException("Invalid or expired OTP"));

        if (user.isVerified()) {
            throw new BadRequestException("Account is already verified");
        }
        if (!otpService.verify(user.getUsername(), request.otp())) {
            throw new InvalidOtpException("Invalid or expired OTP");
        }

        user.setVerified(true);
        return new MessageResponse("Account verified successfully. You can now login.");
    }

    public SignupResponse resendOtp(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadRequestException("No pending verification for this user"));

        if (user.isVerified()) {
            throw new BadRequestException("Account is already verified");
        }

        String otp = otpService.generate(user.getUsername());
        return new SignupResponse("A new OTP has been generated", user.getUsername(),
                user.getRole().getLabel(), null, includeOtpInResponse ? otp : null);
    }

    /**
     * Wrong username or password ends in a BadCredentialsException, which is
     * returned to the client as "Login Failed".
     */
    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));

        User user = userRepository.findByUsername(request.username()).orElseThrow();
        if (!user.isVerified()) {
            throw new AccountNotVerifiedException("Account is not verified. Please verify the OTP sent during sign-up.");
        }

        String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name());
        return new LoginResponse("Login successful", token, "Bearer", jwtUtil.getExpirationSeconds(),
                user.getUsername(), user.getRole().getLabel());
    }

    public MessageResponse logout(Claims claims) {
        tokenBlacklist.revoke(claims.getId(), claims.getExpiration().toInstant());
        return new MessageResponse(claims.getSubject() + " Logged Out");
    }

    private String checkSignupCountry(HttpServletRequest httpRequest) {
        Optional<GeoLocationService.Country> country = geoLocationService.findCountry(httpRequest);

        if (country.isEmpty()) {
            if (!allowOnLookupFailure) {
                throw new LocationUnavailableException("Unable to verify your location. Please try again later.");
            }
            log.warn("Could not determine country for sign-up, allowing as per configuration");
            return "Unknown";
        }

        if (blockedCountries.contains(country.get().code())) {
            log.warn("Sign-up blocked from restricted country {}", country.get().code());
            throw new SignupNotAllowedException("Sign-up is not allowed from your country (" + country.get().name() + ")");
        }
        return country.get().name();
    }
}
