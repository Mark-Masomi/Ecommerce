package com.ecommerce.user_service.exception;

/**
 * Thrown when an authenticated user tries to access a resource they don't own.
 * Distinct from {@code InvalidCredentialsException} (401 = "who are you?")
 * and from {@code AuthenticationException} (also 401, handled by security filter).
 * Mapped to HTTP 403 Forbidden by {@code GlobalExceptionHandler}.
 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
