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

@Service
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey currentKey;
    private final SecretKey previousKey;   // nullable — only set during a rotation window
    private final long expirationMs;
    private final String issuer;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.previous-secret:}") String previousSecret,
            @Value("${jwt.expiration-ms}") long expirationMs,
            @Value("${jwt.issuer}") String issuer) {

        this.currentKey = buildKey(secret, "jwt.secret");
        this.previousKey = (previousSecret == null || previousSecret.isBlank())
                ? null
                : buildKey(previousSecret, "jwt.previous-secret");
        this.expirationMs = expirationMs;
        this.issuer = issuer;
    }

    private static SecretKey buildKey(String secret, String propName) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    propName + " must be at least " + MIN_SECRET_BYTES + " bytes. "
                            + "Generate one with: openssl rand -hex 32");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    /** Always signs with the CURRENT secret. */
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
                .signWith(currentKey, Jwts.SIG.HS256)
                .compact();
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }

    /**
     * Tries the current secret first. If signature fails AND a previous secret
     * is configured, retries with the previous secret — that's the rotation window.
     */
    public Claims parseToken(String token) {
        try {
            return parseWithKey(token, currentKey);
        } catch (JwtException ex) {
            if (previousKey == null) {
                throw ex;
            }
            return parseWithKey(token, previousKey);
        }
    }

    private Claims parseWithKey(String token, SecretKey key) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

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
