package com.ecommerce.user_service.exception;

/**
 * Thrown when a lookup by id or email finds no user.
 * Mapped to HTTP 404 Not Found by {@code GlobalExceptionHandler}.
 */

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(Long id) {
        super("User with id: " +id + " not found" );
    }
}
