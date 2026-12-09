package com.ecommerce.user_service.model;

/**
 * Application roles. Stored as STRING in DB so future roles can be added
 * without renumbering. Spring authorities get the "ROLE_" prefix (e.g. ROLE_ADMIN).
 */

public enum Role {
    CUSTOMER,
    ADMIN
}
