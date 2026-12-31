package com.ecommerce.user_service.config;

import com.ecommerce.user_service.security.JwtAuthFilter;
import com.ecommerce.user_service.security.RateLimitFilter;
import com.ecommerce.user_service.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.config.Customizer;
import org.springframework.http.HttpMethod;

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
    private final JwtAuthFilter jwtAuthFilter;
    private final RateLimitFilter rateLimitFilter;

    public SecurityConfig (RestAuthenticationEntryPoint authenticationEntryPoint,
                           JwtAuthFilter jwtAuthFilter,
                           RateLimitFilter rateLimitFilter){
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.jwtAuthFilter = jwtAuthFilter;
        this.rateLimitFilter = rateLimitFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF is disabled because this API is stateless and uses Bearer tokens
                // in the Authorization header. The browser does not attach these
                // automatically, so classic CSRF does not apply.
                // If cookie-based auth (BFF) is introduced, re-enable CSRF for those
                // routes and configure a CSRF token repository.
                .csrf(csrf -> csrf.disable())
                // Enable CORS using the CorsConfigurationSource bean from CorsConfig.
                // Must be configured before authorization rules so the CORS filter
                // can add headers to preflight responses.
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Browser preflight (OPTIONS) requests never carry a token.
                        // They must be permitted so the CORS filter can answer them.
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
                )
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(authenticationEntryPoint))
                // Rate limiting runs first, anchored to a built-in filter.
                .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                // JWT parsing runs next, also anchored to the same built-in filter.
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * BCrypt password encoder. Injected into {@code UserServiceImpl} to hash passwords
     * on registration and to verify them on login.
     * Strength 10 is the default — around 100ms per hash, which is the point.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Spring Boot auto-registers any {@code Filter} bean with the servlet container.
     * That would cause {@link JwtAuthFilter} to run <b>twice</b> per request
     * (once by Boot, once via the security chain). This registration bean turns
     * off Boot's auto-registration so the filter only runs where we place it —
     * inside the Spring Security filter chain.
     */
    @Bean
    public FilterRegistrationBean<JwtAuthFilter> jwtAuthFilterRegistration(JwtAuthFilter filter) {
        FilterRegistrationBean<JwtAuthFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(RateLimitFilter filter) {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

}
