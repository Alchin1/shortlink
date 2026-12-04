package com.alchin.shortlink.analytics;

import com.alchin.shortlink.analytics.AnalyticsDtos.*;
import com.alchin.shortlink.analytics.AnalyticsRepository.Dimension;
import com.alchin.shortlink.analytics.AnalyticsRepository.Scope;
import com.alchin.shortlink.common.ApiException;
import com.alchin.shortlink.link.LinkDtos.LinkResponse;
import com.alchin.shortlink.link.ShortLink;
import com.alchin.shortlink.link.ShortLinkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {
    private final AnalyticsRepository analytics;
    private final ShortLinkRepository links;
    private final Clock clock;

    public AnalyticsService(AnalyticsRepository analytics, ShortLinkRepository links, Clock clock) {
        this.analytics = analytics;
        this.links = links;
        this.clock = clock;
    }

    record Range(int days, ZoneId zone, LocalDate start, LocalDate end, Instant from) {}

    @Transactional(readOnly = true)
    public LinkAnalyticsResponse forLink(ShortLink link, LinkResponse linkResponse, int days, String tz) {
        Range range = range(days, tz);
        List<DailyPoint> series = fill(range, analytics.daily(Scope.LINK, link.getId(), range.from(), range.zone().getId()));
        return new LinkAnalyticsResponse(linkResponse, range.days(), range.zone().getId(), link.getClickCount(),
                sumClicks(series), sumVisitors(series), series,
                analytics.breakdown(Scope.LINK, link.getId(), range.from(), Dimension.REFERRER, 10),
                analytics.breakdown(Scope.LINK, link.getId(), range.from(), Dimension.BROWSER, 8),
                analytics.breakdown(Scope.LINK, link.getId(), range.from(), Dimension.OS, 8),
                analytics.breakdown(Scope.LINK, link.getId(), range.from(), Dimension.DEVICE, 5));
    }

    @Transactional(readOnly = true)
    public OverviewResponse overview(Long ownerId, int days, String tz, Function<ShortLink, LinkResponse> mapper) {
        Range range = range(days, tz);
        Instant now = clock.instant();
        List<DailyPoint> series = fill(range, analytics.daily(Scope.OWNER, ownerId, range.from(), range.zone().getId()));
        List<LinkResponse> top = links.findTop5ByOwnerIdAndClickCountGreaterThanOrderByClickCountDescCreatedAtDesc(ownerId, 0)
                .stream().map(mapper).toList();
        return new OverviewResponse(links.countByOwnerId(ownerId), links.countActiveByOwnerId(ownerId, now),
                links.sumClicksByOwnerId(ownerId), range.days(), range.zone().getId(),
                sumClicks(series), sumVisitors(series), series, top,
                analytics.breakdown(Scope.OWNER, ownerId, range.from(), Dimension.REFERRER, 5),
                analytics.breakdown(Scope.OWNER, ownerId, range.from(), Dimension.DEVICE, 5));
    }

    Range range(int days, String tz) {
        if (days < 1 || days > 365) throw ApiException.badRequest("days must be between 1 and 365.");
        ZoneId zone;
        try {
            zone = ZoneId.of(tz == null || tz.isBlank() ? "UTC" : tz);
        } catch (DateTimeException e) {
            throw ApiException.badRequest("Unknown time zone: " + tz);
        }
        if (zone instanceof ZoneOffset offset) {
            // Postgres interprets numeric offsets with POSIX (inverted) signs, so only accept named zones.
            if (offset.getTotalSeconds() != 0) throw ApiException.badRequest("Please use a named time zone such as Europe/Berlin.");
            zone = ZoneId.of("UTC");
        }
        LocalDate end = LocalDate.now(clock.withZone(zone));
        LocalDate start = end.minusDays(days - 1L);
        return new Range(days, zone, start, end, start.atStartOfDay(zone).toInstant());
    }

    /** Returns one point per day in the range, with zeros for days without clicks. */
    static List<DailyPoint> fill(Range range, List<DailyPoint> rows) {
        Map<LocalDate, DailyPoint> byDay = rows.stream().collect(Collectors.toMap(DailyPoint::date, p -> p, (a, b) -> a));
        List<DailyPoint> series = new ArrayList<>(range.days());
        for (LocalDate d = range.start(); !d.isAfter(range.end()); d = d.plusDays(1)) {
            series.add(byDay.getOrDefault(d, new DailyPoint(d, 0, 0)));
        }
        return series;
    }

    private static long sumClicks(List<DailyPoint> series) {
        return series.stream().mapToLong(DailyPoint::clicks).sum();
    }

    private static long sumVisitors(List<DailyPoint> series) {
        return series.stream().mapToLong(DailyPoint::visitors).sum();
    }
}
