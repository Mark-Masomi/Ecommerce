package com.ecommerce.user_service.security;


import com.ecommerce.user_service.model.Role;
import com.ecommerce.user_service.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class JwtServiceTest {

    private static final String CURRENT  = "current-secret-must-be-at-least-32-bytes-long-aaa";
    private static final String PREVIOUS = "previous-secret-must-be-at-least-32-bytes-long-bbb";
    private static final String OTHER    = "some-other-secret-must-be-at-least-32-bytes-long-ccc";
    private static final String ISSUER   = "test-issuer";

    private JwtService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new JwtService(CURRENT, PREVIOUS, 900_000L, ISSUER);
        user = User.builder().id(42L).email("t@example.com").role(Role.CUSTOMER).build();
    }

    @Test
    @DisplayName("generateToken signs with CURRENT secret")
    void generateToken_usesCurrentSecret() {
        String token = service.generateToken(user);
        SecretKey k = Keys.hmacShaKeyFor(CURRENT.getBytes(StandardCharsets.UTF_8));
        Claims c = Jwts.parser().verifyWith(k).build().parseSignedClaims(token).getPayload();
        assertThat(c.getSubject()).isEqualTo("42");
    }

    @Test
    @DisplayName("parseToken accepts token signed with CURRENT secret")
    void parseToken_acceptsCurrent() {
        String token = service.generateToken(user);
        assertThat(service.parseToken(token).getSubject()).isEqualTo("42");
    }

    @Test
    @DisplayName("parseToken accepts token signed with PREVIOUS secret (rotation window)")
    void parseToken_acceptsPrevious() {
        String old = signWith(PREVIOUS, "42", ISSUER);
        assertThat(service.parseToken(old).getSubject()).isEqualTo("42");
    }

    @Test
    @DisplayName("parseToken rejects token signed with unknown secret")
    void parseToken_rejectsForeign() {
        String foreign = signWith(OTHER, "42", ISSUER);
        assertThatThrownBy(() -> service.parseToken(foreign)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("constructor rejects short current secret")
    void constructor_rejectsShortCurrent() {
        assertThatThrownBy(() -> new JwtService("short", "", 900_000L, ISSUER))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("jwt.secret");
    }

    @Test
    @DisplayName("constructor rejects short previous secret")
    void constructor_rejectsShortPrevious() {
        assertThatThrownBy(() -> new JwtService(CURRENT, "short", 900_000L, ISSUER))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("previous-secret");
    }

    @Test
    @DisplayName("no previous secret configured → old token rejected")
    void noPreviousSecret_oldTokenRejected() {
        JwtService noRotation = new JwtService(CURRENT, "", 900_000L, ISSUER);
        String old = signWith(PREVIOUS, "42", ISSUER);
        assertThatThrownBy(() -> noRotation.parseToken(old)).isInstanceOf(JwtException.class);
    }

    // helper: build a token manually with a given secret
    private String signWith(String secret, String sub, String iss) {
        SecretKey k = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        Date now = new Date();
        return Jwts.builder()
                .subject(sub).issuer(iss)
                .issuedAt(now).expiration(new Date(now.getTime() + 900_000))
                .signWith(k, Jwts.SIG.HS256)
                .compact();
    }

}
