package com.ecommerce.user_service.config;

import com.ecommerce.user_service.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security rules for user-service.
 *
 * <p>Design choices and why:
 * <ul>
 *   <li><b>Stateless sessions</b> — auth is via a JWT in the Authorization header,
 *       not a cookie. There is nothing for the server to remember between requests.</li>
 *   <li><b>CSRF disabled</b> — CSRF protections defend cookie-based session auth.
 *       A JWT sent explicitly in an Authorization header is not sent automatically by
 *       the browser, so CSRF does not apply.</li>
 *   <li><b>Deny by default</b> — only explicitly allowed paths are public. Everything
 *       else requires authentication. New endpoints are protected unless we add them
 *       to the allow list, which is the safe direction for mistakes to fail.</li>
 *   <li><b>H2 console + Swagger are permitted</b> — they are dev tools. If this service
 *       is ever deployed, those paths must be locked down or the H2 console disabled.</li>
 * </ul>
 */

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final RestAuthenticationEntryPoint authenticationEntryPoint;

    public SecurityConfig (RestAuthenticationEntryPoint authenticationEntryPoint){
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{
        http
                // Stateless: no server-side session; no CSRF token; auth comes from a header.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Authorization rules — evaluated top-to-bottom, first match wins.
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll
                                ()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                // H2 console renders in an iframe; the default X-Frame-Options=DENY blocks it.
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))

                // Explicitly off — we are a JWT-only API. Leaving them on would make
                // /login form and Basic-Auth popups available, which we do not want.
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                // Custom 401 handler so "not logged in" is 401 (not 403).
                .exceptionHandling(ex -> ex.authenticationEntryPoint(authenticationEntryPoint));

        return http.build();
    }

    /**
     * BCrypt password encoder. Injected into {@code UserServiceImpl} to hash passwords
     * on registration and to verify them on login.
     * Strength 10 is the default — around 100ms per hash, which is the point.
     */
    public PasswordEncoder passwordEncoder () {
        return new BCryptPasswordEncoder();
    }

}
