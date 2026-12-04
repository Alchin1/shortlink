package com.alchin.shortlink.web;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppShellIntegrationTest extends IntegrationTestBase {

    @Test
    void homePageHasCanonicalUrlSocialCardsAndStructuredData() {
        Browser.Response home = browser().get("/", "Accept", "text/html");
        assertEquals(200, home.status());
        assertTrue(home.header("Content-Type").startsWith("text/html"));
        String html = home.body();
        assertTrue(html.contains("<title>Shortlink: short links, QR codes and click analytics</title>"), html);
        assertTrue(html.contains("<link rel=\"canonical\" href=\"" + baseUrl() + "/\" />"));
        assertTrue(html.contains("<meta property=\"og:image\" content=\"" + baseUrl() + "/og-image.png\" />"));
        assertTrue(html.contains("<meta name=\"robots\" content=\"index, follow\" />"));
        assertTrue(html.contains("application/ld+json"));
        assertEquals(1, html.split("<title>", -1).length - 1, "exactly one title");
    }

    @Test
    void publicPagesGetTheirOwnTitlesAndPrivatePagesAreNoindex() {
        String about = browser().get("/about").body();
        assertTrue(about.contains("<title>About · Shortlink</title>"), about);
        assertTrue(about.contains("<link rel=\"canonical\" href=\"" + baseUrl() + "/about\" />"));
        assertFalse(about.contains("ld+json"));

        for (String path : new String[]{"/dashboard", "/settings", "/links/1", "/reset-password", "/unlock/abc"}) {
            String html = browser().get(path).body();
            assertTrue(html.contains("noindex, nofollow"), path);
            assertFalse(html.contains("rel=\"canonical\""), path);
        }
    }

    @Test
    void unavailableShortLinksAreNotIndexed() {
        Browser.Response missing = browser().get("/noSuchLink9", "Accept", "text/html");
        assertEquals(404, missing.status());
        assertTrue(missing.body().contains("<title>Link unavailable · Shortlink</title>"));
        assertTrue(missing.body().contains("noindex, nofollow"));
    }
}
