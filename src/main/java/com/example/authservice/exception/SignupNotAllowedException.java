package com.example.authservice.exception;

/** Sign-up attempted from a restricted country. */
public class SignupNotAllowedException extends RuntimeException {

    public SignupNotAllowedException(String message) {
        super(message);
    }
}
