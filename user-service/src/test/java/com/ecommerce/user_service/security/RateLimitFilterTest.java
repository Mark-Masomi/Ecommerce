package com.ecommerce.user_service.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
@TestPropertySource(properties = {
        "rate-limit.auth.capacity=3",
        "rate-limit.auth.refill-tokens=3",
        "rate-limit.auth.refill-period-minutes=1"
})
public class RateLimitFilterTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String LOGIN_BODY =
            "{\"email\":\"nobody@example.com\",\"password\":\"WrongPass1!\"}";

    @Test
    void underLimit_requestsPassThrough() throws Exception {
        String ip = "10.1.0.1";
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(req -> { req.setRemoteAddr(ip); return req; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(LOGIN_BODY))
                    .andExpect(status().isUnauthorized());   // 401 (wrong creds), not 429
        }
    }

    @Test
    void overLimit_returns429WithRetryAfter() throws Exception {
        String ip = "10.1.0.2";
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(req -> { req.setRemoteAddr(ip); return req; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(LOGIN_BODY))
                    .andExpect(status().isUnauthorized());
        }

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(req -> { req.setRemoteAddr(ip); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_BODY))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("\"status\":429");
        assertThat(body).contains("Too Many Requests");
    }

    @Test
    void differentIps_haveSeparateBuckets() throws Exception {
        String ipA = "10.1.0.3";
        String ipB = "10.1.0.4";

        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(req -> { req.setRemoteAddr(ipA); return req; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(LOGIN_BODY))
                    .andExpect(status().isUnauthorized());
        }
        // ipA now limited
        mockMvc.perform(post("/api/auth/login")
                        .with(req -> { req.setRemoteAddr(ipA); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_BODY))
                .andExpect(status().isTooManyRequests());

        // ipB unaffected
        mockMvc.perform(post("/api/auth/login")
                        .with(req -> { req.setRemoteAddr(ipB); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonAuthPath_notRateLimited() throws Exception {
        String ip = "10.1.0.5";
        // 5 requests to /api/users/me — should be 401 (no auth), never 429
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(get("/api/users/me")
                            .with(req -> { req.setRemoteAddr(ip); return req; }))
                    .andExpect(status().isUnauthorized());
        }
    }

}
