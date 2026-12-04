package com.alchin.shortlink.link;

import com.alchin.shortlink.config.AppProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Builds absolute short URLs from PUBLIC_BASE_URL, or from the current request when it is not set. */
@Component
public class PublicUrls {
    private final String configuredBase;

    public PublicUrls(AppProperties properties) {
        String base = properties.baseUrl();
        this.configuredBase = base == null || base.isBlank() ? null : base.trim().replaceAll("/+$", "");
    }

    public String base() {
        return configuredBase != null ? configuredBase : ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }

    public String shortUrl(String code) {
        return base() + "/" + code;
    }
}
