package com.alchin.shortlink.link;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "short_links")
public class ShortLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(name = "original_url", nullable = false, length = 2048)
    private String originalUrl;

    @Column(length = 200)
    private String title;

    @Column(name = "owner_id")
    private Long ownerId;

    @Column(name = "custom_alias", nullable = false)
    private boolean customAlias;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    /** Maintained atomically in SQL by the click recorder; never written through the entity. */
    @Column(name = "click_count", nullable = false, insertable = false, updatable = false)
    private long clickCount;

    @Column(name = "last_clicked_at", insertable = false, updatable = false)
    private Instant lastClickedAt;

    /** BCrypt hash of the visitor password, or null for a public link. */
    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    protected ShortLink() {}

    public ShortLink(String code, String originalUrl, String title, Long ownerId, boolean customAlias,
                     Instant expiresAt, Instant now) {
        this.code = code;
        this.originalUrl = originalUrl;
        this.title = title;
        this.ownerId = ownerId;
        this.customAlias = customAlias;
        this.expiresAt = expiresAt;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(String originalUrl, String title, Instant expiresAt, boolean active, Instant now) {
        this.originalUrl = originalUrl;
        this.title = title;
        this.expiresAt = expiresAt;
        this.active = active;
        this.updatedAt = now;
    }

    public void protectWith(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isPasswordProtected() {
        return passwordHash != null;
    }

    public void changeAlias(String alias) {
        this.code = alias;
        this.customAlias = true;
    }

    public boolean isExpiredAt(Instant now) {
        return expiresAt != null && !now.isBefore(expiresAt);
    }

    public LinkStatus statusAt(Instant now) {
        if (!active) return LinkStatus.DISABLED;
        if (isExpiredAt(now)) return LinkStatus.EXPIRED;
        return LinkStatus.ACTIVE;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getOriginalUrl() { return originalUrl; }
    public String getTitle() { return title; }
    public Long getOwnerId() { return ownerId; }
    public boolean isCustomAlias() { return customAlias; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public long getClickCount() { return clickCount; }
    public Instant getLastClickedAt() { return lastClickedAt; }
    public String getPasswordHash() { return passwordHash; }
}
