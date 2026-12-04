package com.alchin.shortlink.link;

import com.alchin.shortlink.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Builds absolute short URLs from PUBLIC_BASE_URL, or from the current request when it is not set. */
@Component
public class PublicUrls {
    private static final Logger log = LoggerFactory.getLogger(PublicUrls.class);
    private final String configuredBase;

    public PublicUrls(AppProperties properties) {
        this.configuredBase = normalize(properties.baseUrl());
        String platformUrl = normalize(System.getenv("RENDER_EXTERNAL_URL"));
        if (configuredBase != null && platformUrl != null && !configuredBase.equalsIgnoreCase(platformUrl)) {
            log.warn("PUBLIC_BASE_URL ({}) differs from the service URL ({}). Short links will use {}; "
                    + "unless that is a custom domain pointing at this service, they will not resolve.",
                    configuredBase, platformUrl, configuredBase);
        }
    }

    static String normalize(String base) {
        return base == null || base.isBlank() ? null : base.trim().replaceAll("/+$", "");
    }

    public String base() {
        return configuredBase != null ? configuredBase : ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }

    public String shortUrl(String code) {
        return base() + "/" + code;
    }
}
