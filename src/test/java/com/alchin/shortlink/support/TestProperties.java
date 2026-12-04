package com.alchin.shortlink.support;

import com.alchin.shortlink.config.AppProperties;

import java.time.Duration;
import java.util.List;

public final class TestProperties {
    private TestProperties() {}

    public static AppProperties defaults() {
        return withRateLimit(new AppProperties.RateLimit(true, 10, 20, 200, 120, 300));
    }

    public static AppProperties withRateLimit(AppProperties.RateLimit rateLimit) {
        return new AppProperties(
                "https://sho.rt",
                new AppProperties.Jwt("unit-test-secret-unit-test-secret-0123456789", Duration.ofDays(7), "sl_session", false),
                rateLimit,
                new AppProperties.Safety(List.of("blocked.example"), ""));
    }
}
