package com.alchin.shortlink.link;

import java.util.Locale;
import java.util.Set;

/** Aliases that would collide with application routes or look official. */
public final class ReservedCodes {
    private static final Set<String> RESERVED = Set.of(
            "api", "app", "about", "admin", "administrator", "assets", "static", "login", "logout", "signin",
            "signout", "signup", "register", "dashboard", "links", "link", "settings", "account", "privacy",
            "terms", "help", "support", "docs", "status", "health", "actuator", "swagger-ui", "v3", "index",
            "favicon", "robots", "sitemap", "manifest", "shortlink", "www", "qr", "null", "undefined", "root");

    private ReservedCodes() {}

    public static boolean isReserved(String code) {
        return RESERVED.contains(code.toLowerCase(Locale.ROOT));
    }
}
