package com.alchin.shortlink.analytics;

import com.alchin.shortlink.auth.SigningKeys;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Component
public class ClickEventFactory {
    private final byte[] key;

    public ClickEventFactory(SigningKeys keys) {
        this.key = keys.analyticsKey();
    }

    /** Builds a click event, or returns empty for bots, crawlers and link-preview fetchers. */
    public Optional<ClickEvent> from(Long linkId, HttpServletRequest request, Instant now) {
        return from(linkId, request, now, request.getHeader(HttpHeaders.REFERER));
    }

    /** Variant with an explicit referrer, used when the click is completed from Shortlink's own unlock page. */
    public Optional<ClickEvent> from(Long linkId, HttpServletRequest request, Instant now, String referer) {
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        UserAgentParser.Info ua = UserAgentParser.parse(userAgent);
        if (ua.bot()) return Optional.empty();
        String visitor = visitorHash(request.getRemoteAddr(), userAgent, LocalDate.ofInstant(now, ZoneOffset.UTC));
        return Optional.of(new ClickEvent(linkId, now, referrerHost(referer),
                ua.browser(), ua.os(), ua.device(), visitor));
    }

    /**
     * A keyed hash of IP + user agent + day. It lets us count unique visitors per day without
     * storing IP addresses, and cannot be linked across days.
     */
    String visitorHash(String ip, String userAgent, LocalDate day) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] digest = mac.doFinal((day + "|" + ip + "|" + userAgent).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static String referrerHost(String referer) {
        if (referer == null || referer.isBlank()) return null;
        try {
            String host = URI.create(referer.trim()).getHost();
            if (host == null) return null;
            host = host.toLowerCase(Locale.ROOT);
            if (host.startsWith("www.")) host = host.substring(4);
            return host.length() > 255 ? host.substring(0, 255) : host;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
