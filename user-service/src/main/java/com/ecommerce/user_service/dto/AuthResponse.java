package com.ecommerce.user_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Returned by {@code POST /api/auth/register} and {@code POST /api/auth/login}.
 * Frontend stores {@code accessToken} and sends it as
 * {@code Authorization: Bearer <token> }
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(name = "AuthResponse", description = "JWT + user info after successful auth")
public class AuthResponse {

    @Schema(description = "Signed JWT access token")
    private String accessToken;

    @Schema(description = "Token scheme - always \"Bearer\"", example = "Bearer")
    private String tokenType;

    @Schema(description = "Token lifetime in seconds", example = "900")
    private Long expiresIn;

    private UserResponse user;
}
