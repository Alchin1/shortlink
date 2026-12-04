package com.alchin.shortlink.analytics;

import com.alchin.shortlink.analytics.AnalyticsDtos.OverviewResponse;
import com.alchin.shortlink.auth.AuthUser;
import com.alchin.shortlink.link.LinkDtos.LinkResponse;
import com.alchin.shortlink.link.PublicUrls;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;

@RestController
@Tag(name = "Analytics")
public class StatsController {
    private final AnalyticsService analytics;
    private final PublicUrls urls;
    private final Clock clock;

    public StatsController(AnalyticsService analytics, PublicUrls urls, Clock clock) {
        this.analytics = analytics;
        this.urls = urls;
        this.clock = clock;
    }

    @GetMapping("/api/stats/overview")
    @Operation(summary = "Account-wide totals and click trends across all of your links")
    public OverviewResponse overview(@AuthenticationPrincipal AuthUser user,
                                     @RequestParam(defaultValue = "30") int days,
                                     @RequestParam(defaultValue = "UTC") String tz) {
        return analytics.overview(user.id(), days, tz,
                link -> LinkResponse.from(link, urls.shortUrl(link.getCode()), clock.instant()));
    }
}
