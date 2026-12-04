package com.alchin.shortlink.analytics;

import java.time.Instant;

/** One human visit to a short link. No IP address or full user agent is stored. */
public record ClickEvent(Long linkId, Instant at, String referrerHost, String browser, String os, String device,
                         String visitorHash) {}
