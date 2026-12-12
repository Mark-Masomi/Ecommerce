package com.ecommerce.user_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Payload for {@code Post /api/auth/login}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(name = "LoginRequest", description = "Credentials for authentication")
public class LoginRequest {

    @Schema(example = "jane.doe@example.com")
    @NotBlank(message = "Email is required")
    @Email
    private String email;

    @Schema(example = "S3cure!Pass")
    @NotBlank(message = "Password is required")
    private String password;

    @Override
    public String toString(){
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
