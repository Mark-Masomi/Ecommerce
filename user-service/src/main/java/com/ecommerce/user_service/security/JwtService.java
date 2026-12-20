package com.ecommerce.user_service.security;

import com.ecommerce.user_service.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Issues and validates JWTs for user-service.
 *
 * <p>Tokens are signed with HS256 using a secret from {@code jwt.secret}
 * (the {@code JWT_SECRET} environment variable). The secret is validated
 * once at construction — an undersized or missing secret fails the
 * application startup rather than producing tokens nobody should trust.
 *
 * <p>Claims we put in every token:
 * <ul>
 *   <li>{@code sub} — user id (as a string; JWT subjects are strings)</li>
 *   <li>{@code email} — the user's email</li>
 *   <li>{@code role} — {@code CUSTOMER} or {@code ADMIN}</li>
 *   <li>{@code iss} — issuer ({@code jwt.issuer}), verified on parse</li>
 *   <li>{@code iat} / {@code exp} — issued-at / expiry, both set</li>
 * </ul>
 */
@Service
public class JwtService {

    /** HS256 needs a 256-bit key. 32 bytes is the minimum acceptable size. */
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final long expirationMs;
    private final String issuer;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-ms}") long expirationMs,
            @Value("${jwt.issuer}") String issuer) {

        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "jwt.secret must be at least " + MIN_SECRET_BYTES + " bytes. "
                            + "Generate one with: openssl rand -hex 32");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
        this.issuer = issuer;
    }

    /**
     * Build and sign a JWT for the given user. Called after register/login succeeds.
     */
    public String generateToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .issuer(issuer)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** Token lifetime in seconds — used by AuthResponse so clients can schedule refresh. */
    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }

    /**
     * Parse and verify. Throws {@link JwtException} on any failure:
     * bad signature, expired, wrong issuer, malformed.
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Safe boolean wrapper for callers that don't want to catch exceptions. */
    public boolean isValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Long extractUserId(String token) {
        return Long.valueOf(parseToken(token).getSubject());
    }

    public String extractEmail(String token) {
        return parseToken(token).get("email", String.class);
    }

    public String extractRole(String token) {
        return parseToken(token).get("role", String.class);
    }
}
