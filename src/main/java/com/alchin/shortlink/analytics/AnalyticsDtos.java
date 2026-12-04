package com.alchin.shortlink.analytics;

import com.alchin.shortlink.link.LinkDtos.LinkResponse;

import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record DailyPoint(LocalDate date, long clicks, long visitors) {}

    public record Breakdown(String label, long value) {}

    public record LinkAnalyticsResponse(LinkResponse link, int days, String timezone, long totalClicks, long clicks,
                                        long visitors, List<DailyPoint> series, List<Breakdown> referrers,
                                        List<Breakdown> browsers, List<Breakdown> operatingSystems,
                                        List<Breakdown> devices) {}

    public record OverviewResponse(long totalLinks, long activeLinks, long totalClicks, int days, String timezone,
                                   long clicks, long visitors, List<DailyPoint> series, List<LinkResponse> topLinks,
                                   List<Breakdown> referrers, List<Breakdown> devices) {}
}
