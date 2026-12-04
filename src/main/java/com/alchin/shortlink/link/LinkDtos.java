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
            Instant expiresAt) {}

    /** Full replacement of the editable fields. A null expiresAt removes the expiration. */
    public record UpdateLinkRequest(
            @NotBlank(message = "Please enter a URL.") @Size(max = 2048, message = "URLs can be at most 2048 characters.") String url,
            @Size(max = 32, message = "Aliases can be at most 32 characters.") String alias,
            @Size(max = 200, message = "Titles can be at most 200 characters.") String title,
            Instant expiresAt,
            Boolean active) {}

    public record LinkResponse(Long id, String code, String shortUrl, String originalUrl, String title,
                               boolean customAlias, boolean active, LinkStatus status, Instant createdAt,
                               Instant updatedAt, Instant expiresAt, long clickCount, Instant lastClickedAt) {
        public static LinkResponse from(ShortLink link, String shortUrl, Instant now) {
            return new LinkResponse(link.getId(), link.getCode(), shortUrl, link.getOriginalUrl(), link.getTitle(),
                    link.isCustomAlias(), link.isActive(), link.statusAt(now), link.getCreatedAt(), link.getUpdatedAt(),
                    link.getExpiresAt(), link.getClickCount(), link.getLastClickedAt());
        }
    }

    public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {}
}
