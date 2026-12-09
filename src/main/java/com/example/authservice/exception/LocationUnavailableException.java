package com.example.authservice.exception;

/** The user's country could not be determined during sign-up. */
public class LocationUnavailableException extends RuntimeException {

    public LocationUnavailableException(String message) {
        super(message);
    }
}
