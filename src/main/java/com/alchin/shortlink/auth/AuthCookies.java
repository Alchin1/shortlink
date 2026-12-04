package com.alchin.shortlink.auth;

import com.alchin.shortlink.config.AppProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** The session cookie: HttpOnly so scripts cannot read it, SameSite=Lax to limit cross-site sends. */
@Component
public class AuthCookies {
    private final String name;
    private final boolean secure;

    public AuthCookies(AppProperties properties) {
        this.name = properties.jwt().cookieName();
        this.secure = properties.jwt().cookieSecure();
    }

    public String session(String token, Duration ttl) {
        return build(token, ttl).toString();
    }

    public String cleared() {
        return build("", Duration.ZERO).toString();
    }

    private ResponseCookie build(String value, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
    }
}
