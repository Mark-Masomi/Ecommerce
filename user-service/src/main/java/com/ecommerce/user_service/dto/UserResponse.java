package com.ecommerce.user_service.dto;

import com.ecommerce.user_service.model.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
/**
 * Public view of a user. Deliberately excludes password, version, updatedAt.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(name = "UserResponse", description = "User information returned by the API")
public class UserResponse {

    @Schema(example = "42")
    private Long id;

    @Schema(example = "Jane")
    private String firstName;

    @Schema(example = "Doe")
    private String lastName;

    @Schema(example = "Jane.doe@example.com")
    private String email;

    @Schema(example = "CUSTOMER")
    private Role role;

    @Schema(example = "true")
    private boolean enabled;

    @Schema(example = "2025-12-11T10:15:30Z")
    private Instant createdAt;
}
