package com.alchin.shortlink.link;

import com.alchin.shortlink.common.ApiException;
import com.alchin.shortlink.link.LinkDtos.CreateLinkRequest;
import com.alchin.shortlink.link.LinkDtos.UpdateLinkRequest;
import com.alchin.shortlink.safety.UrlSafetyService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

@Service
public class ShortLinkService {
    public static final int GENERATED_CODE_LENGTH = 7;
    private static final int MAX_GENERATION_ATTEMPTS = 10;
    private static final Pattern ALIAS_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{3,32}$");

    private final ShortLinkRepository repository;
    private final CodeGenerator codeGenerator;
    private final UrlSafetyService urlSafety;
    private final LinkCache cache;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public ShortLinkService(ShortLinkRepository repository, CodeGenerator codeGenerator, UrlSafetyService urlSafety,
                            LinkCache cache, PasswordEncoder passwordEncoder, Clock clock) {
        this.passwordEncoder = passwordEncoder;
        this.repository = repository;
        this.codeGenerator = codeGenerator;
        this.urlSafety = urlSafety;
        this.cache = cache;
        this.clock = clock;
    }

    /** Creates a link. {@code ownerId} is null for anonymous links, which cannot use aliases or be managed later. */
    @Transactional
    public ShortLink create(Long ownerId, CreateLinkRequest request, String serviceHost) {
        String url = urlSafety.validate(request.url(), serviceHost);
        Instant now = clock.instant();
        validateExpiry(request.expiresAt(), now);

        String alias = trimToNull(request.alias());
        String code;
        if (alias != null) {
            if (ownerId == null) throw ApiException.unauthorized("Sign in to choose a custom alias.");
            validateAlias(alias);
            ensureAvailable(alias);
            code = alias;
        } else {
            code = uniqueCode();
        }
        String title = ownerId == null ? null : trimToNull(request.title());
        ShortLink link = new ShortLink(code, url, title, ownerId, alias != null, request.expiresAt(), now);
        String password = blankToNull(request.password());
        if (password != null) {
            if (ownerId == null) throw ApiException.unauthorized("Sign in to protect a link with a password.");
            link.protectWith(hashLinkPassword(password));
        }
        try {
            return repository.saveAndFlush(link);
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict("The alias \"" + code + "\" is already taken.");
        }
    }

    @Transactional(readOnly = true)
    public Page<ShortLink> list(Long ownerId, String query, String status, String sort, int page, int size) {
        Instant now = clock.instant();
        String q = trimToNull(query);
        String statusFilter = status == null || status.isBlank() ? "all" : status.toLowerCase(Locale.ROOT);
        if (!List.of("all", "active", "expired", "disabled").contains(statusFilter)) {
            throw ApiException.badRequest("Unknown status filter: " + status);
        }

        Specification<ShortLink> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("ownerId"), ownerId));
            if (q != null) {
                String like = "%" + escapeLike(q.toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), like, '\\'),
                        cb.like(cb.lower(root.get("originalUrl")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("title"), "")), like, '\\')));
            }
            switch (statusFilter) {
                case "active" -> {
                    predicates.add(cb.isTrue(root.get("active")));
                    predicates.add(cb.or(cb.isNull(root.get("expiresAt")), cb.greaterThan(root.<Instant>get("expiresAt"), now)));
                }
                case "expired" -> {
                    predicates.add(cb.isNotNull(root.get("expiresAt")));
                    predicates.add(cb.lessThanOrEqualTo(root.<Instant>get("expiresAt"), now));
                }
                case "disabled" -> predicates.add(cb.isFalse(root.get("active")));
                default -> { }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Sort order = switch (sort == null ? "newest" : sort.toLowerCase(Locale.ROOT)) {
            case "newest" -> Sort.by(Sort.Order.desc("createdAt"));
            case "oldest" -> Sort.by(Sort.Order.asc("createdAt"));
            case "clicks" -> Sort.by(Sort.Order.desc("clickCount"), Sort.Order.desc("createdAt"));
            case "recent" -> Sort.by(Sort.Order.desc("lastClickedAt").nullsLast(), Sort.Order.desc("createdAt"));
            case "alias" -> Sort.by(Sort.Order.asc("code"));
            default -> throw ApiException.badRequest("Unknown sort order: " + sort);
        };
        int safeSize = Math.min(Math.max(size, 1), 100);
        return repository.findAll(spec, PageRequest.of(Math.max(page, 0), safeSize, order.and(Sort.by(Sort.Order.desc("id")))));
    }

    @Transactional(readOnly = true)
    public ShortLink getOwned(Long ownerId, Long id) {
        return repository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> ApiException.notFound("Link not found."));
    }

    @Transactional
    public ShortLink update(Long ownerId, Long id, UpdateLinkRequest request, String serviceHost) {
        ShortLink link = getOwned(ownerId, id);
        Instant now = clock.instant();
        String previousCode = link.getCode();
        String url = urlSafety.validate(request.url(), serviceHost);

        String alias = trimToNull(request.alias());
        if (alias != null && !alias.equals(previousCode)) {
            validateAlias(alias);
            ensureAvailable(alias);
            link.changeAlias(alias);
        }
        if (!Objects.equals(request.expiresAt(), link.getExpiresAt())) {
            validateExpiry(request.expiresAt(), now);
        }
        boolean active = request.active() == null ? link.isActive() : request.active();
        link.update(url, trimToNull(request.title()), request.expiresAt(), active, now);
        String password = blankToNull(request.password());
        if (Boolean.TRUE.equals(request.removePassword())) {
            link.protectWith(null);
        } else if (password != null) {
            link.protectWith(hashLinkPassword(password));
        }
        try {
            repository.saveAndFlush(link);
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict("The alias \"" + link.getCode() + "\" is already taken.");
        }
        cache.evict(previousCode);
        cache.evict(link.getCode());
        return link;
    }

    @Transactional
    public void delete(Long ownerId, Long id) {
        ShortLink link = getOwned(ownerId, id);
        repository.delete(link);
        cache.evict(link.getCode());
    }

    /**
     * Checks a visitor password for a protected link and returns the link to redirect to.
     * Unknown, expired and disabled links fail the same way they do for plain redirects.
     */
    public ResolvedLink unlock(String code, String password) {
        ResolvedLink link = cache.resolve(code).orElseThrow(() -> ApiException.notFound("Short link not found."));
        if (!link.isAvailableAt(clock.instant())) {
            throw new ApiException(org.springframework.http.HttpStatus.GONE, "This short link has expired or been disabled.");
        }
        if (link.passwordProtected() && (password == null || !passwordEncoder.matches(password, link.passwordHash()))) {
            throw ApiException.unauthorized("Incorrect password.");
        }
        return link;
    }

    private String hashLinkPassword(String password) {
        if (password.length() < 4) throw ApiException.badRequest("Link passwords must be at least 4 characters.");
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw ApiException.badRequest("Passwords can be at most 72 bytes.");
        }
        return passwordEncoder.encode(password);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private String uniqueCode() {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            String code = codeGenerator.next(GENERATED_CODE_LENGTH);
            if (!repository.existsByCode(code)) return code;
        }
        throw new IllegalStateException("Could not generate a unique short code");
    }

    private void ensureAvailable(String alias) {
        if (repository.existsByCode(alias)) {
            throw ApiException.conflict("The alias \"" + alias + "\" is already taken.");
        }
    }

    static void validateAlias(String alias) {
        if (!ALIAS_PATTERN.matcher(alias).matches()) {
            throw ApiException.badRequest("Aliases must be 3-32 characters using letters, numbers, hyphens or underscores.");
        }
        if (ReservedCodes.isReserved(alias)) {
            throw ApiException.badRequest("\"" + alias + "\" is reserved. Please choose another alias.");
        }
    }

    private static void validateExpiry(Instant expiresAt, Instant now) {
        if (expiresAt != null && !expiresAt.isAfter(now)) {
            throw ApiException.badRequest("The expiration date must be in the future.");
        }
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
