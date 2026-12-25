package com.ecommerce.user_service.controller;

import com.ecommerce.user_service.dto.UserResponse;
import com.ecommerce.user_service.exception.ForbiddenException;
import com.ecommerce.user_service.model.Role;
import com.ecommerce.user_service.security.UserPrincipal;
import com.ecommerce.user_service.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * User profile endpoints. Every route requires a valid JWT — {@code SecurityConfig}
 * has {@code anyRequest().authenticated()} and only {@code /api/auth/**} is public.
 *
 * <p>The authenticated identity arrives via {@code @AuthenticationPrincipal},
 * populated by {@code JwtAuthFilter} from the JWT claims (no DB lookup per request).
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "User profile operations — require a Bearer JWT")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Returns the caller's own profile. Reads the user id from the JWT via
     * {@code UserPrincipal}, then delegates to the service for a fresh read.
     */
    @GetMapping("/me")
    @Operation(
            summary = "Get the authenticated user's profile",
            description = "Reads the identity from the JWT — no id parameter needed."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile returned"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT")
    })
    public ResponseEntity<UserResponse> getMe(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(userService.getById(principal.id()));
    }

    /**
     * Returns any user's profile — self or ADMIN only. A CUSTOMER trying to read
     * someone else's profile gets 403.
     */
    @GetMapping("/{id}")
    @Operation(
            summary = "Get a user profile by id",
            description = "Self or ADMIN only. Other users get 403 Forbidden."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile returned"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT"),
            @ApiResponse(responseCode = "403", description = "Not allowed to view this user"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public ResponseEntity<UserResponse> getById(@PathVariable Long id,
                                                @AuthenticationPrincipal UserPrincipal principal) {

        // Authorization rule: self OR ADMIN. Not self and not admin → 403.
        // We check manually rather than with @PreAuthorize because it reads more clearly
        // and keeps the exact same error shape as our other exceptions.
        boolean isSelf = principal.id().equals(id);
        boolean isAdmin = principal.role() == Role.ADMIN;

        if (!isSelf && !isAdmin) {
            throw new ForbiddenException("You can only view your own profile");
        }

        return ResponseEntity.ok(userService.getById(id));
    }

}
