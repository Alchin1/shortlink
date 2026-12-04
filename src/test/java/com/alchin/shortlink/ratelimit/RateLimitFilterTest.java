package com.alchin.shortlink.ratelimit;

import com.alchin.shortlink.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitFilterTest {
    private final RateLimitFilter filter = new RateLimitFilter(new AppProperties.RateLimit(true, 2, 3, 100, 5, 50));

    private MockHttpServletResponse send(String method, String path, String ip) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void blocksLoginAttemptsAboveTheLimitPerIp() throws Exception {
        assertEquals(200, send("POST", "/api/auth/login", "198.51.100.1").getStatus());
        assertEquals(200, send("POST", "/api/auth/login", "198.51.100.1").getStatus());
        MockHttpServletResponse blocked = send("POST", "/api/auth/login", "198.51.100.1");
        assertEquals(429, blocked.getStatus());
        assertNotNull(blocked.getHeader("Retry-After"));
        assertTrue(blocked.getContentAsString().contains("Too many requests"));
        // Another client is unaffected.
        assertEquals(200, send("POST", "/api/auth/login", "198.51.100.2").getStatus());
    }

    @Test
    void limitsAnonymousLinkCreationAndRedirectsSeparately() throws Exception {
        for (int i = 0; i < 3; i++) assertEquals(200, send("POST", "/api/links", "198.51.100.3").getStatus());
        assertEquals(429, send("POST", "/api/links", "198.51.100.3").getStatus());
        assertEquals(200, send("GET", "/abc1234", "198.51.100.3").getStatus());
        // Redirect budget (5/min) is independent of the link-creation budget.
        assertEquals("3", send("GET", "/abc1234", "198.51.100.3").getHeader("X-RateLimit-Remaining"));
    }

    @Test
    void staticAssetsAreNotLimited() throws Exception {
        for (int i = 0; i < 20; i++) {
            MockHttpServletResponse response = send("GET", "/assets/index-abc.js", "198.51.100.4");
            assertEquals(200, response.getStatus());
            assertNull(response.getHeader("X-RateLimit-Limit"));
        }
    }

    @Test
    void disabledFilterPassesEverything() throws Exception {
        RateLimitFilter off = new RateLimitFilter(new AppProperties.RateLimit(false, 1, 1, 1, 1, 1));
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
            MockHttpServletResponse response = new MockHttpServletResponse();
            off.doFilter(request, response, new MockFilterChain());
            assertEquals(200, response.getStatus());
        }
    }
}
