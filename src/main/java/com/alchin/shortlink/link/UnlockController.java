package com.alchin.shortlink.link;

import com.alchin.shortlink.analytics.ClickEventFactory;
import com.alchin.shortlink.analytics.ClickRecorder;
import com.alchin.shortlink.link.LinkDtos.UnlockRequest;
import com.alchin.shortlink.link.LinkDtos.UnlockResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.Instant;

@RestController
@RequestMapping("/api/unlock")
@Tag(name = "Redirects")
public class UnlockController {
    private final ShortLinkService links;
    private final ClickRecorder clickRecorder;
    private final ClickEventFactory clickEvents;
    private final Clock clock;

    public UnlockController(ShortLinkService links, ClickRecorder clickRecorder, ClickEventFactory clickEvents, Clock clock) {
        this.links = links;
        this.clickRecorder = clickRecorder;
        this.clickEvents = clickEvents;
        this.clock = clock;
    }

    @PostMapping("/{code}")
    @Operation(summary = "Unlock a password-protected link",
            description = "Returns the destination URL when the password is correct and records the click.")
    public ResponseEntity<UnlockResponse> unlock(@PathVariable String code, @Valid @RequestBody UnlockRequest body,
                                                 HttpServletRequest request) {
        ResolvedLink link = links.unlock(code, body.password());
        Instant now = clock.instant();
        clickEvents.from(link.id(), request, now, body.referrer()).ifPresent(clickRecorder::record);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new UnlockResponse(link.url()));
    }
}
