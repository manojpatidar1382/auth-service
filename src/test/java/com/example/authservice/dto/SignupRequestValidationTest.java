package com.example.authservice.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class SignupRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void validRequestPasses() {
        assertThat(validate("john_smith01", "john_smith@example.com", "Secret@123", "Standard User")).isEmpty();
        assertThat(validate("admin_user01", "admin_user@example.com", "Admin#2024", "Administrator")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"short", "abc1234"})
    void usernameShorterThan8IsRejected(String username) {
        assertThat(fields(validate(username, "john_smith@example.com", "Secret@123", "Standard User")))
                .containsExactly("username");
    }

    @Test
    void usernameLongerThan50IsRejected() {
        assertThat(fields(validate("a".repeat(51), "john_smith@example.com", "Secret@123", "Standard User")))
                .containsExactly("username");
    }

    @ParameterizedTest
    @ValueSource(strings = {"johnsmith@example.com", "john_smith.example.com", "john_smith@", "@_example.com"})
    void emailWithoutAtOrUnderscoreIsRejected(String email) {
        assertThat(fields(validate("john_smith01", email, "Secret@123", "Standard User")))
                .containsExactly("email");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Sec@12",          // too short
            "Secret@123456",   // too long (13)
            "secret@123",      // no capital letter
            "SECRET@123",      // no small letter
            "Secret@abc",      // no number
            "Secret1234"       // no special character
    })
    void weakPasswordIsRejected(String password) {
        assertThat(fields(validate("john_smith01", "john_smith@example.com", password, "Standard User")))
                .containsExactly("password");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Admin", "standard", "Guest", ""})
    void unknownUserTypeIsRejected(String userType) {
        assertThat(fields(validate("john_smith01", "john_smith@example.com", "Secret@123", userType)))
                .containsExactly("userType");
    }

    private Set<ConstraintViolation<SignupRequest>> validate(String username, String email, String password, String userType) {
        return validator.validate(new SignupRequest(username, email, password, userType));
    }

    private Set<String> fields(Set<ConstraintViolation<SignupRequest>> violations) {
        return violations.stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
