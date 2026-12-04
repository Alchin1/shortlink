package com.alchin.shortlink.web;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeoControllerIntegrationTest extends IntegrationTestBase {

    @Test
    void robotsPointsToTheSitemapAndHidesPrivateAreas() {
        Browser.Response robots = browser().get("/robots.txt");
        assertEquals(200, robots.status());
        assertTrue(robots.header("Content-Type").startsWith("text/plain"));
        assertTrue(robots.body().contains("Sitemap: " + baseUrl() + "/sitemap.xml"));
        for (String path : new String[]{"/api/", "/dashboard", "/settings", "/links/", "/unlock/"}) {
            assertTrue(robots.body().contains("Disallow: " + path), path);
        }
    }

    @Test
    void sitemapListsThePublicPages() {
        Browser.Response sitemap = browser().get("/sitemap.xml");
        assertEquals(200, sitemap.status());
        assertTrue(sitemap.header("Content-Type").contains("xml"));
        for (String path : SeoController.PUBLIC_PAGES) {
            assertTrue(sitemap.body().contains("<loc>" + baseUrl() + path + "</loc>"), path);
        }
        assertFalse(sitemap.body().contains("/dashboard"));
    }
}
