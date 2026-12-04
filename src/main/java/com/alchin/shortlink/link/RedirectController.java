package com.alchin.shortlink.link;

import com.alchin.shortlink.analytics.ClickEventFactory;
import com.alchin.shortlink.analytics.ClickRecorder;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@RestController
public class RedirectController {
    private static final String FALLBACK_PAGE = """
            <!doctype html><html lang="en"><head><meta charset="utf-8"><title>Link unavailable - Shortlink</title></head>
            <body style="font-family:system-ui;text-align:center;padding:4rem">
            <h1>This link is unavailable</h1><p>It may have expired, been disabled, or never existed.</p>
            <p><a href="/">Go to Shortlink</a></p></body></html>""";

    private final LinkCache cache;
    private final ClickRecorder clickRecorder;
    private final ClickEventFactory clickEvents;
    private final Clock clock;
    private volatile byte[] appShell;

    public RedirectController(LinkCache cache, ClickRecorder clickRecorder, ClickEventFactory clickEvents, Clock clock) {
        this.cache = cache;
        this.clickRecorder = clickRecorder;
        this.clickEvents = clickEvents;
        this.clock = clock;
    }

    /** Redirects with 302 (not 301) so browsers don't cache it: every visit is counted and edits apply immediately. */
    @GetMapping("/{code:[A-Za-z0-9_-]{3,32}}")
    public ResponseEntity<?> redirect(@PathVariable String code, HttpServletRequest request) {
        Instant now = clock.instant();
        ResolvedLink link = cache.resolve(code).orElse(null);
        if (link == null) return unavailable(request, HttpStatus.NOT_FOUND, "Short link not found.");
        if (!link.isAvailableAt(now)) return unavailable(request, HttpStatus.GONE, "This short link has expired or been disabled.");

        if (link.passwordProtected()) {
            String accept = request.getHeader(HttpHeaders.ACCEPT);
            if (accept != null && accept.contains("text/html")) {
                // The app's unlock page asks for the password and then completes the redirect.
                return ResponseEntity.status(HttpStatus.FOUND).location(URI.create("/unlock/" + link.code()))
                        .cacheControl(CacheControl.noStore()).header("X-Robots-Tag", "noindex").build();
            }
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).body(Map.of(
                    "status", 401, "error", "Unauthorized", "message", "This link is password protected.",
                    "passwordRequired", true, "timestamp", now.toString()));
        }
        if ("GET".equals(request.getMethod())) {
            clickEvents.from(link.id(), request, now).ifPresent(clickRecorder::record);
        }
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(link.url()))
                .cacheControl(CacheControl.noStore())
                .header("X-Robots-Tag", "noindex")
                .build();
    }

    private ResponseEntity<?> unavailable(HttpServletRequest request, HttpStatus status, String message) {
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        if (accept != null && accept.contains("text/html")) {
            // The React app renders a friendly "link unavailable" page for unknown paths.
            return ResponseEntity.status(status).contentType(MediaType.TEXT_HTML).cacheControl(CacheControl.noStore()).body(appShell());
        }
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(), "error", status.getReasonPhrase(), "message", message,
                "timestamp", Instant.now().toString()));
    }

    private byte[] appShell() {
        byte[] page = appShell;
        if (page == null) {
            ClassPathResource index = new ClassPathResource("static/index.html");
            try (InputStream in = index.getInputStream()) {
                page = in.readAllBytes();
            } catch (IOException e) {
                page = FALLBACK_PAGE.getBytes(StandardCharsets.UTF_8);
            }
            appShell = page;
        }
        return page;
    }
}
