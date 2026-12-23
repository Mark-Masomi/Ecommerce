package com.ecommerce.user_service.security;

import com.ecommerce.user_service.model.Role;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Reads the {@code Authorization: Bearer <token>} header on every request,
 * verifies the JWT, and — if valid — populates the {@code SecurityContext}
 * with the caller's identity.
 *
 * <p>When the header is absent, malformed, or the token is invalid/expired,
 * this filter does <b>not</b> throw. It leaves the context unauthenticated
 * and lets Spring Security's authorization rules decide (via
 * {@link RestAuthenticationEntryPoint}) whether the request was permitted
 * anonymously or must be rejected with a 401.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final String HEADER_NAME = "Authorization";
    private static final String HEADER_PREFIX = "Bearer";

    private final JwtService jwtService;

    public JwtAuthFilter (JwtService jwtService){
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(@NotNull HttpServletRequest request,
                                    @NotNull HttpServletResponse response,
                                    @NotNull FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader(HEADER_NAME);

        // No header, wrong scheme, or already authenticated → do nothing.
        if(header == null
                || !header.startsWith(HEADER_PREFIX)
                || SecurityContextHolder.getContext().getAuthentication() != null ){
            filterChain.doFilter(request,response);
            return;
        }

        String token = header.substring(HEADER_PREFIX.length()).trim();

        try {
            Claims claims = jwtService.parseToken(token);
            Long userId = Long.valueOf(claims.getSubject());
            String email = claims.get("email" , String.class);
            Role role = Role.valueOf(claims.get("role" , String.class));

            UserPrincipal principal = new UserPrincipal(userId,email,role);
            List<SimpleGrantedAuthority> authorities =
                    List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null , authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (Exception ex){
            // Expired, tampered, wrong issuer, malformed — all mean "not authenticated".
            // Log at debug only: attackers will probe with bad tokens constantly.
            SecurityContextHolder.clearContext();
            log.debug("JWT rejected for {} {}: {}",
                    request.getMethod(), request.getRequestURI(), ex.getMessage());
        }
        filterChain.doFilter(request,response);
    }
}
