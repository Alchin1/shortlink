package com.alchin.shortlink.link;

import com.alchin.shortlink.analytics.ClickEventFactory;
import com.alchin.shortlink.analytics.ClickRecorder;
import com.alchin.shortlink.web.AppShell;
import com.alchin.shortlink.web.PageMeta;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@RestController
public class RedirectController {
    private final LinkCache cache;
    private final ClickRecorder clickRecorder;
    private final ClickEventFactory clickEvents;
    private final Clock clock;
    private final AppShell shell;

    public RedirectController(LinkCache cache, ClickRecorder clickRecorder, ClickEventFactory clickEvents, Clock clock,
                              AppShell shell) {
        this.shell = shell;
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
            return ResponseEntity.status(status).contentType(new MediaType(MediaType.TEXT_HTML, java.nio.charset.StandardCharsets.UTF_8)).cacheControl(CacheControl.noStore()).body(shell.render(request.getRequestURI(), PageMeta.UNAVAILABLE));
        }
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(), "error", status.getReasonPhrase(), "message", message,
                "timestamp", Instant.now().toString()));
    }

}
