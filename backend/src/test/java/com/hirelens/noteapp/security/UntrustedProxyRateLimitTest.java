package com.hirelens.noteapp.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Sin proxy de confianza, rotar X-Real-IP no debe evadir los límites. */
@SpringBootTest(properties = { "app.ratelimit.trust-proxy-headers=false", "app.ratelimit.register.capacity=2" })
@AutoConfigureMockMvc
class UntrustedProxyRateLimitTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void spoofedIpHeaderDoesNotBypassLoginLimit() throws Exception {
        assertBlockedAfter(5, "/api/users/login", 401,
                "{\"email\":\"nobody@x.com\",\"password\":\"whatever\"}");
    }

    @Test
    void registerHasItsOwnLimit() throws Exception {
        assertBlockedAfter(2, "/api/users/register", 400, "{}");
    }

    private void assertBlockedAfter(int capacity, String path, int expectedStatus, String body) throws Exception {
        for (int i = 0; i <= capacity; i++) {
            mockMvc.perform(post(path).header("X-Real-IP", "198.51.100." + i)
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().is(i < capacity ? expectedStatus : 429));
        }
    }
}
