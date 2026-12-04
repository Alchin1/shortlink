package com.alchin.shortlink.web;

import com.alchin.shortlink.link.PublicUrls;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/** robots.txt and sitemap.xml with absolute URLs for the configured public origin. */
@RestController
public class SeoController {
    static final List<String> PUBLIC_PAGES = List.of("/", "/about", "/register", "/login", "/privacy", "/terms");

    private final PublicUrls urls;

    public SeoController(PublicUrls urls) {
        this.urls = urls;
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> robots() {
        String body = """
                User-agent: *
                Allow: /
                Disallow: /api/
                Disallow: /dashboard
                Disallow: /links/
                Disallow: /settings
                Disallow: /unlock/
                Disallow: /reset-password
                Disallow: /verify-email

                Sitemap: %s/sitemap.xml
                """.formatted(urls.base());
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic()).body(body);
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> sitemap() {
        String base = urls.base();
        String entries = PUBLIC_PAGES.stream()
                .map(path -> "  <url><loc>%s%s</loc><priority>%s</priority></url>".formatted(
                        xml(base), path, "/".equals(path) ? "1.0" : "0.6"))
                .collect(Collectors.joining("\n"));
        String body = """
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                %s
                </urlset>
                """.formatted(entries);
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic()).body(body);
    }

    private static String xml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
