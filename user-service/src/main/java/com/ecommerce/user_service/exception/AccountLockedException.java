package com.ecommerce.user_service.exception;

import java.time.Instant;

/** Account is temporarily locked after too many failed logins → 423 Locked. */
public class AccountLockedException extends RuntimeException {

    private final Instant lockedUntil;

    public AccountLockedException(Instant lockedUntil) {
        super("Account is temporarily locked due to too many failed login attempts. Try again later.");

        this.lockedUntil = lockedUntil;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

}
