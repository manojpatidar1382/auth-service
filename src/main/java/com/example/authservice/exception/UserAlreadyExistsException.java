package com.example.authservice.exception;

/** Username or email is already registered. */
public class UserAlreadyExistsException extends RuntimeException {

    public UserAlreadyExistsException(String message) {
        super(message);
    }
}
