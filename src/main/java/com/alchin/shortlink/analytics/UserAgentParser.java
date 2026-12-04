package com.alchin.shortlink.analytics;

import java.util.Locale;
import java.util.regex.Pattern;

/** Small, dependency-free classifier for browser, operating system and device type. */
public final class UserAgentParser {
    private static final Pattern BOT = Pattern.compile(
            "bot|crawl|spider|slurp|facebookexternalhit|embedly|preview|whatsapp|telegram|discord|skype|"
                    + "headless|lighthouse|monitor|uptime|python-requests|python-urllib|go-http-client|curl/|wget|"
                    + "httpclient|okhttp|axios|node-fetch|scrapy|feedfetcher|validator");

    private UserAgentParser() {}

    public record Info(String browser, String os, String device, boolean bot) {}

    public static Info parse(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return new Info("Unknown", "Unknown", "Unknown", true);
        }
        String ua = userAgent.toLowerCase(Locale.ROOT);
        boolean bot = BOT.matcher(ua).find();
        return new Info(browser(ua), os(ua), device(ua), bot);
    }

    private static String browser(String ua) {
        if (ua.contains("edg/") || ua.contains("edga/") || ua.contains("edgios/")) return "Edge";
        if (ua.contains("opr/") || ua.contains("opera")) return "Opera";
        if (ua.contains("samsungbrowser")) return "Samsung Internet";
        if (ua.contains("firefox/") || ua.contains("fxios/")) return "Firefox";
        if (ua.contains("chrome/") || ua.contains("crios/") || ua.contains("chromium/")) return "Chrome";
        if (ua.contains("safari/") && ua.contains("version/")) return "Safari";
        return "Other";
    }

    private static String os(String ua) {
        if (ua.contains("windows")) return "Windows";
        if (ua.contains("iphone") || ua.contains("ipad") || ua.contains("ipod")) return "iOS";
        if (ua.contains("android")) return "Android";
        if (ua.contains("cros")) return "ChromeOS";
        if (ua.contains("mac os x") || ua.contains("macintosh")) return "macOS";
        if (ua.contains("linux")) return "Linux";
        return "Other";
    }

    private static String device(String ua) {
        if (ua.contains("ipad") || ua.contains("tablet") || (ua.contains("android") && !ua.contains("mobile"))) return "Tablet";
        if (ua.contains("mobi") || ua.contains("iphone") || ua.contains("ipod")) return "Mobile";
        return "Desktop";
    }
}
