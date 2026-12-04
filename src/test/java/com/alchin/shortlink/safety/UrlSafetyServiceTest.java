package com.alchin.shortlink.safety;

import com.alchin.shortlink.common.ApiException;
import com.alchin.shortlink.support.TestProperties;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UrlSafetyServiceTest {
    private final UrlSafetyService service;

    UrlSafetyServiceTest() {
        var props = TestProperties.defaults();
        service = new UrlSafetyService(props, new SafeBrowsingClient(props));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://example.com",
            "http://example.com/path?q=1#frag",
            "https://sub.domain.example.co.uk:8443/a/b",
            "https://xn--bcher-kva.example/",
            "https://8.8.8.8/dns",
            "https://[2001:4860:4860::8888]/"
    })
    void acceptsPublicHttpUrls(String url) {
        assertEquals(url, service.validate("  " + url + " ", "localhost"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "   ", "example.com", "ftp://example.com/file", "javascript:alert(1)", "data:text/html,hi",
            "https://", "https://exa mple.com", "https://user:pass@example.com", "https://paypal.com@evil.example",
            "http://localhost:8080", "http://app.localhost", "http://printer.local", "http://intranet",
            "http://127.0.0.1", "http://10.0.0.5", "http://192.168.1.1/admin", "http://172.16.0.1", "http://169.254.169.254/latest",
            "http://100.64.0.1", "http://0.0.0.0", "http://[::1]/", "http://[fd00::1]/", "http://0x7f.0.0.1",
            "https://bit.ly/abc", "https://www.tinyurl.com/x", "https://sho.rt/abc1234", "https://www.sho.rt/abc",
            "https://blocked.example/path", "https://sub.blocked.example"
    })
    void rejectsUnsafeOrInvalidUrls(String url) {
        assertThrows(ApiException.class, () -> service.validate(url, "localhost"));
    }

    @org.junit.jupiter.api.Test
    void rejectsLinksToTheServingHost() {
        assertThrows(ApiException.class, () -> service.validate("https://myshort.app/abc", "myshort.app"));
    }

    @org.junit.jupiter.api.Test
    void rejectsOverlongUrls() {
        String url = "https://example.com/" + "a".repeat(UrlSafetyService.MAX_URL_LENGTH);
        assertThrows(ApiException.class, () -> service.validate(url, "localhost"));
    }
}
