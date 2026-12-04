package com.alchin.shortlink.link;

import java.time.Instant;

/** The minimal, immutable data needed to serve a redirect; this is what the cache holds. */
public record ResolvedLink(Long id, String code, String url, boolean active, Instant expiresAt, String passwordHash) {
    static ResolvedLink from(ShortLink link) {
        return new ResolvedLink(link.getId(), link.getCode(), link.getOriginalUrl(), link.isActive(), link.getExpiresAt(),
                link.getPasswordHash());
    }

    public boolean passwordProtected() {
        return passwordHash != null;
    }

    public boolean isAvailableAt(Instant now) {
        return active && (expiresAt == null || now.isBefore(expiresAt));
    }
}
