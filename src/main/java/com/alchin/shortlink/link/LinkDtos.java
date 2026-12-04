package com.alchin.shortlink.link;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class LinkDtos {
    private LinkDtos() {}

    public record CreateLinkRequest(
            @NotBlank(message = "Please enter a URL.") @Size(max = 2048, message = "URLs can be at most 2048 characters.") String url,
            @Size(max = 32, message = "Aliases can be at most 32 characters.") String alias,
            @Size(max = 200, message = "Titles can be at most 200 characters.") String title,
            Instant expiresAt,
            @Size(max = 72, message = "Passwords can be at most 72 characters.") String password) {
        public CreateLinkRequest(String url, String alias, String title, Instant expiresAt) {
            this(url, alias, title, expiresAt, null);
        }
    }

    /**
     * Full replacement of the editable fields. A null expiresAt removes the expiration. A non-blank
     * password sets a new visitor password, removePassword=true makes the link public again, and
     * otherwise the current password setting is kept.
     */
    public record UpdateLinkRequest(
            @NotBlank(message = "Please enter a URL.") @Size(max = 2048, message = "URLs can be at most 2048 characters.") String url,
            @Size(max = 32, message = "Aliases can be at most 32 characters.") String alias,
            @Size(max = 200, message = "Titles can be at most 200 characters.") String title,
            Instant expiresAt,
            Boolean active,
            @Size(max = 72, message = "Passwords can be at most 72 characters.") String password,
            Boolean removePassword) {
        public UpdateLinkRequest(String url, String alias, String title, Instant expiresAt, Boolean active) {
            this(url, alias, title, expiresAt, active, null, null);
        }
    }

    public record UnlockRequest(@NotBlank(message = "Please enter the password.") @Size(max = 72) String password,
                                @Size(max = 2048) String referrer) {}

    public record UnlockResponse(String url) {}

    public record LinkResponse(Long id, String code, String shortUrl, String originalUrl, String title,
                               boolean customAlias, boolean active, LinkStatus status, Instant createdAt,
                               Instant updatedAt, Instant expiresAt, long clickCount, Instant lastClickedAt,
                               boolean passwordProtected) {
        public static LinkResponse from(ShortLink link, String shortUrl, Instant now) {
            return new LinkResponse(link.getId(), link.getCode(), shortUrl, link.getOriginalUrl(), link.getTitle(),
                    link.isCustomAlias(), link.isActive(), link.statusAt(now), link.getCreatedAt(), link.getUpdatedAt(),
                    link.getExpiresAt(), link.getClickCount(), link.getLastClickedAt(), link.isPasswordProtected());
        }
    }

    public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {}
}
