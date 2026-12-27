package com.ecommerce.user_service.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Pure unit tests for {@link CorsConfig}'s fail-fast checks — no Spring context.
 * These verify that misconfiguration causes an exception during bean creation,
 * so the application refuses to start rather than running wide-open.
 */
public class CorsConfigTest {

    @Test
    @DisplayName("Wildcard '*' origin → IllegalStateException at startup")
    void wildcardOrigin_throwsAtStartup() {
        Environment env = mock(Environment.class);

        assertThatThrownBy(() -> new CorsConfig("*", env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("wildcard");
    }

    @Test
    @DisplayName("Prod profile with empty origins → IllegalStateException at startup")
    void prodProfile_emptyOrigins_throwsAtStartup() {
        Environment env = mock(Environment.class);
        when(env.acceptsProfiles(Profiles.of("prod"))).thenReturn(true);

        assertThatThrownBy(() -> new CorsConfig("", env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("production");
    }

    @Test
    @DisplayName("Dev profile with empty origins → no exception (local dev can omit CORS)")
    void devProfile_emptyOrigins_allowed() {
        Environment env = mock(Environment.class);
        when(env.acceptsProfiles(Profiles.of("prod"))).thenReturn(false);

        assertThatCode(() -> new CorsConfig("", env))
                .doesNotThrowAnyException();
    }

}
