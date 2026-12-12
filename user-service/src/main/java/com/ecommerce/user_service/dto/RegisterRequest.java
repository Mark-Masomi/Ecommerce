package com.ecommerce.user_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Payload for {@code POST /api/auth/register}.
 * Password is raw here — hashing happens in {@code UserServiceImpl}.
 */

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(name = "RegisterRequest", description = "Registration payload for a new user")
public class RegisterRequest {

    @Schema(description = "First name", example = "Jane")
    @NotBlank(message = "First name is required")
    @Size(max = 100)
    private String firstName;

    @Schema(description = "Last name" , example = "Doe")
    @NotBlank(message = "Last name is required")
    @Size(max = 100)
    private String lastName;

    @Schema(description = "Unique email adress" , example = "jane.doe@example.com")
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid address")
    @Size(max = 255)
    private String email;

    @Schema(
            description = "Raw password. Min 8 chars. Must contain at least one uppercase letter, "
                    + "one lowercase letter, one number, and one special character. No spaces.",
            example = "S3cure!Pass"
    )
    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s])\\S+$",
            message = "Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character. Spaces are not allowed."
    )
    private String password;

    /** Prevents the raw password from leaking into logs via toString(). */
    @Override
    public String toString(){
        return "RegisterRequest[firstName="+ firstName
                + ", lastName="+ lastName
                + ", email=" + email
                + ", password=***";
    }
}
