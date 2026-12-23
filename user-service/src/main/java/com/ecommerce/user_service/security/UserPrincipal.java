package com.ecommerce.user_service.security;

import com.ecommerce.user_service.model.Role;

/**
 * Lightweight authenticated identity placed in the SecurityContext.
 *
 * <p>Deliberately a {@code record}, not the JPA {@code User} entity:
 * <ul>
 *   <li>Immutable — no risk of accidental mutation</li>
 *   <li>No JPA session/lazy-loading surprises when serialized</li>
 *   <li>Does not carry the password hash</li>
 * </ul>
 *
 * <p>Downstream controllers use it via
 * {@code @AuthenticationPrincipal UserPrincipal principal}.
 */

public record UserPrincipal(Long id, String email, Role role) {}
