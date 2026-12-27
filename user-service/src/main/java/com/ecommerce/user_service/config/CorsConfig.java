package com.ecommerce.user_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * CORS policy for user-service.
 *
 * <p>Design:
 * <ul>
 *   <li>Allowed origins come from {@code cors.allowed-origins} (env var
 *       {@code CORS_ALLOWED_ORIGINS}). In dev, {@code application-dev.yml}
 *       supplies {@code http://localhost:4200}.</li>
 *   <li>No wildcard is ever accepted — {@code *} throws at startup.</li>
 *   <li>In the {@code prod} profile, an empty origin list also throws:
 *       production must explicitly configure origins.</li>
 *   <li>{@code allowCredentials=false}: we use Bearer tokens in the
 *       {@code Authorization} header, not cookies. Set to true only when
 *       a cookie-based BFF is introduced, and only with explicit origins.</li>
 *   <li>Methods and headers are restricted to what the Angular client
 *       actually sends to this service.</li>
 * </ul>
 */
@Configuration
public class CorsConfig {

    private final List<String> allowedOrigins;

    public CorsConfig(@Value("${cors.allowed-origins:}") String originsRaw,
                      Environment environment) {

        this.allowedOrigins = Arrays.stream(originsRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        // Fail fast: wildcard is never allowed.
        if (this.allowedOrigins.contains("*")) {
            throw new IllegalStateException(
                    "CORS misconfigured: wildcard '*' is not allowed. " +
                            "Set explicit origins in cors.allowed-origins / CORS_ALLOWED_ORIGINS.");
        }

        // Fail fast in production: must have at least one explicit origin.
        if (environment.acceptsProfiles(Profiles.of("prod")) && this.allowedOrigins.isEmpty()) {
            throw new IllegalStateException(
                    "CORS misconfigured: 'cors.allowed-origins' is empty in production. " +
                            "Set CORS_ALLOWED_ORIGINS to your frontend origin(s), e.g. https://shop.example.com");
        }
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));

        // Bearer tokens are sent explicitly by Angular — the browser does not
        // attach credentials automatically. Keep this false until we add
        // cookie-based auth (BFF). If set to true later, origins must remain
        // explicit — never '*'.
        config.setAllowCredentials(false);

        // Cache the preflight decision for 1 hour to reduce OPTIONS traffic.
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

}
