package com.ecommerce.user_service.exception;

/**
 * Thrown when login fails for any reason — email not found, or password
 * mismatch. Deliberately uses one generic message for both cases so
 * attackers cannot enumerate which emails are registered.
 * Mapped to HTTP 401 Unauthorized by {@code GlobalExceptionHandler}.
 */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Invalid credentials");
    }
}
