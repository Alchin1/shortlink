package com.alchin.shortlink.link;

import com.alchin.shortlink.analytics.AnalyticsDtos.LinkAnalyticsResponse;
import com.alchin.shortlink.analytics.AnalyticsService;
import com.alchin.shortlink.auth.AuthUser;
import com.alchin.shortlink.link.LinkDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.Instant;

@RestController
@RequestMapping("/api/links")
@Tag(name = "Links")
public class LinkController {
    private final ShortLinkService links;
    private final AnalyticsService analytics;
    private final PublicUrls urls;
    private final Clock clock;

    public LinkController(ShortLinkService links, AnalyticsService analytics, PublicUrls urls, Clock clock) {
        this.links = links;
        this.analytics = analytics;
        this.urls = urls;
        this.clock = clock;
    }

    @PostMapping
    @Operation(summary = "Shorten a URL", description = "Works anonymously. Signed-in users can also set a custom alias and title, and manage the link later.")
    public ResponseEntity<LinkResponse> create(@AuthenticationPrincipal AuthUser user,
                                               @Valid @RequestBody CreateLinkRequest request,
                                               HttpServletRequest http) {
        ShortLink link = links.create(user == null ? null : user.id(), request, http.getServerName());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(link));
    }

    @GetMapping
    @Operation(summary = "List your links with search, filtering, sorting and pagination")
    public PageResponse<LinkResponse> list(@AuthenticationPrincipal AuthUser user,
                                           @Parameter(description = "Matches alias, destination URL or title") @RequestParam(required = false) String q,
                                           @Parameter(description = "all | active | expired | disabled") @RequestParam(defaultValue = "all") String status,
                                           @Parameter(description = "newest | oldest | clicks | recent | alias") @RequestParam(defaultValue = "newest") String sort,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        Page<ShortLink> result = links.list(user.id(), q, status, sort, page, size);
        return new PageResponse<>(result.map(this::toResponse).getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one of your links")
    public LinkResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return toResponse(links.getOwned(user.id(), id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a link's destination, alias, title, expiration or enabled state")
    public LinkResponse update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                               @Valid @RequestBody UpdateLinkRequest request, HttpServletRequest http) {
        return toResponse(links.update(user.id(), id, request, http.getServerName()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a link and its analytics")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        links.delete(user.id(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/analytics")
    @Operation(summary = "Click analytics for one of your links")
    public LinkAnalyticsResponse analytics(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                           @Parameter(description = "Number of days, 1-365") @RequestParam(defaultValue = "30") int days,
                                           @Parameter(description = "IANA time zone for daily buckets") @RequestParam(defaultValue = "UTC") String tz) {
        ShortLink link = links.getOwned(user.id(), id);
        return analytics.forLink(link, toResponse(link), days, tz);
    }

    @GetMapping(value = "/{id}/analytics.csv", produces = "text/csv")
    @Operation(summary = "Export analytics for one of your links as CSV",
            description = "dataset=daily: one row per day with clicks and unique visitors. dataset=clicks: one row per click "
                    + "(time, referrer, browser, OS, device; at most 100,000 rows).")
    public void exportCsv(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                          @RequestParam(defaultValue = "30") int days,
                          @RequestParam(defaultValue = "UTC") String tz,
                          @RequestParam(defaultValue = "daily") String dataset,
                          jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        ShortLink link = links.getOwned(user.id(), id);
        // Validate before committing the response so errors still return JSON.
        if (!dataset.equals("daily") && !dataset.equals("clicks")) {
            throw com.alchin.shortlink.common.ApiException.badRequest("dataset must be daily or clicks.");
        }
        String filename = "shortlink-%s-%s-%dd.csv".formatted(link.getCode(), dataset, days);
        java.io.StringWriter buffer = new java.io.StringWriter();
        analytics.exportCsv(link, days, tz, dataset, buffer);
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition",
                org.springframework.http.ContentDisposition.attachment().filename(filename).build().toString());
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(buffer.toString());
    }

    private LinkResponse toResponse(ShortLink link) {
        Instant now = clock.instant();
        return LinkResponse.from(link, urls.shortUrl(link.getCode()), now);
    }
}
