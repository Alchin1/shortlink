package com.alchin.shortlink.analytics;

import com.alchin.shortlink.analytics.AnalyticsDtos.DailyPoint;
import com.alchin.shortlink.common.ApiException;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsServiceTest {
    private final AnalyticsService service = new AnalyticsService(null, null,
            Clock.fixed(Instant.parse("2026-03-10T23:30:00Z"), ZoneOffset.UTC));

    @Test
    void rangeStartsAtLocalMidnightInRequestedZone() {
        AnalyticsService.Range range = service.range(7, "Europe/Berlin");
        // 23:30 UTC on Mar 10 is already Mar 11 in Berlin (UTC+1).
        assertEquals(LocalDate.of(2026, 3, 11), range.end());
        assertEquals(LocalDate.of(2026, 3, 5), range.start());
        assertEquals(Instant.parse("2026-03-04T23:00:00Z"), range.from());
    }

    @Test
    void fillsMissingDaysWithZeros() {
        AnalyticsService.Range range = service.range(3, "UTC");
        List<DailyPoint> series = AnalyticsService.fill(range, List.of(new DailyPoint(LocalDate.of(2026, 3, 9), 4, 2)));
        assertEquals(3, series.size());
        assertEquals(new DailyPoint(LocalDate.of(2026, 3, 8), 0, 0), series.get(0));
        assertEquals(4, series.get(1).clicks());
        assertEquals(0, series.get(2).clicks());
    }

    @Test
    void validatesRangeAndZone() {
        assertThrows(ApiException.class, () -> service.range(0, "UTC"));
        assertThrows(ApiException.class, () -> service.range(366, "UTC"));
        assertThrows(ApiException.class, () -> service.range(7, "Mars/Olympus"));
        assertThrows(ApiException.class, () -> service.range(7, "+03:00"));
        assertEquals(ZoneId.of("UTC"), service.range(7, "Z").zone());
    }
}
