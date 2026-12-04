package com.alchin.shortlink.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String baseUrl, Jwt jwt, RateLimit rateLimit, Safety safety) {

    public record Jwt(String secret, Duration ttl, String cookieName, boolean cookieSecure) {}

    public record RateLimit(boolean enabled,
                            int authPerMinute,
                            int anonymousLinksPerHour,
                            int userLinksPerHour,
                            int redirectsPerMinute,
                            int apiPerMinute) {}

    public record Safety(List<String> blockedDomains, String safeBrowsingApiKey) {
        public Safety {
            blockedDomains = blockedDomains == null ? List.of() : List.copyOf(blockedDomains);
        }
    }
}
