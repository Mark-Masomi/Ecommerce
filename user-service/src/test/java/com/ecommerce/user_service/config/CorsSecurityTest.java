package com.ecommerce.user_service.config;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the CORS policy end-to-end through the full Spring Security filter chain.
 *
 * <p>{@code @ActiveProfiles({"dev", "test"})} loads:
 * <ul>
 *   <li>{@code application-dev.yml} → supplies {@code cors.allowed-origins=http://localhost:4200}</li>
 *   <li>{@code application-test.yml} → supplies test JWT secret, test H2 DB, Eureka disabled</li>
 * </ul>
 * That combination is exactly what we want: the real dev CORS config, but with
 * test-safe secrets and infrastructure.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
public class CorsSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CorsConfigurationSource corsConfigurationSource;

    @Test
    @DisplayName("Preflight from allowed Angular dev origin → 200 with CORS headers")
    void preflight_fromAllowedOrigin_returnsCorsHeaders() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type,Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")))
                // allowCredentials=false → header must be absent entirely
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test
    @DisplayName("Preflight from disallowed origin → 403, no Access-Control-Allow-Origin")
    void preflight_fromDisallowedOrigin_rejected() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    @DisplayName("Preflight to protected endpoint without token → 200 (CORS filter short-circuits)")
    void preflight_toProtectedEndpoint_noTokenRequired() throws Exception {
        mockMvc.perform(options("/api/users/me")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    @DisplayName("Actual GET from disallowed origin → 403 even with a valid JWT")
    void actualRequest_fromDisallowedOrigin_rejectedEvenWithValidToken() throws Exception {
        // Register a fresh user (unique email — no collision with other test runs).
        String email = "cors-test-" + UUID.randomUUID() + "@example.com";
        String registerBody = """
                {"firstName":"Test","lastName":"User","email":"%s","password":"S3cure!Pass"}
                """.formatted(email);

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andReturn();

        String body = registerResult.getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");
        assertThat(token).isNotBlank();

        // Now hit a protected endpoint with the VALID token, but from a disallowed origin.
        // The CORS filter runs BEFORE the JWT filter, so the request is rejected
        // with 403 regardless of the token being valid — exactly what we want:
        // browsers from untrusted origins can't reach our API at all.
        mockMvc.perform(get("/api/users/me")
                        .header("Origin", "https://evil.example")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    @DisplayName("CORS config: allowCredentials is false (Bearer tokens, not cookies)")
    void corsConfiguration_doesNotAllowCredentials() {
        CorsConfiguration config = corsConfigurationSource.getCorsConfiguration(
                new MockHttpServletRequest("GET", "/api/users/me"));

        assertThat(config).isNotNull();
        assertThat(config.getAllowCredentials()).isFalse();
        assertThat(config.getAllowedOrigins())
                .containsExactly("http://localhost:4200")
                .doesNotContain("*");
    }
}
