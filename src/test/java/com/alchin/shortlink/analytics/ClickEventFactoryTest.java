package com.alchin.shortlink.analytics;

import com.alchin.shortlink.auth.SigningKeys;
import com.alchin.shortlink.support.TestProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ClickEventFactoryTest {
    private final ClickEventFactory factory = new ClickEventFactory(new SigningKeys(TestProperties.defaults()));

    @Test
    void extractsReferrerHostWithoutPathOrWww() {
        assertEquals("google.com", ClickEventFactory.referrerHost("https://www.google.com/search?q=secret"));
        assertEquals("news.ycombinator.com", ClickEventFactory.referrerHost("https://news.ycombinator.com/item?id=1"));
        assertNull(ClickEventFactory.referrerHost(""));
        assertNull(ClickEventFactory.referrerHost("not a url"));
    }

    @Test
    void ignoresBots() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/abc1234");
        request.addHeader("User-Agent", "Googlebot/2.1");
        assertTrue(factory.from(1L, request, Instant.now()).isEmpty());
    }

    @Test
    void buildsEventForBrowsers() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/abc1234");
        request.addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0) AppleWebKit/537.36 Chrome/131.0 Safari/537.36");
        request.addHeader("Referer", "https://twitter.com/someone/status/1");
        request.setRemoteAddr("203.0.113.9");
        ClickEvent event = factory.from(42L, request, Instant.parse("2026-01-01T10:00:00Z")).orElseThrow();
        assertEquals(42L, event.linkId());
        assertEquals("twitter.com", event.referrerHost());
        assertEquals("Chrome", event.browser());
        assertEquals("Desktop", event.device());
        assertEquals(16, event.visitorHash().length());
    }

    @Test
    void visitorHashIsStableWithinADayAndRotatesDaily() {
        LocalDate day = LocalDate.of(2026, 1, 1);
        String a = factory.visitorHash("203.0.113.9", "UA", day);
        assertEquals(a, factory.visitorHash("203.0.113.9", "UA", day));
        assertNotEquals(a, factory.visitorHash("203.0.113.9", "UA", day.plusDays(1)));
        assertNotEquals(a, factory.visitorHash("203.0.113.10", "UA", day));
        assertFalse(a.contains("203"), "the IP address must not be recoverable from the hash");
    }
}
