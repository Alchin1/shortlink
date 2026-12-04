package com.alchin.shortlink.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

/**
 * Single-use, expiring tokens for links sent by email. The raw token only exists in the email;
 * the database stores its SHA-256 hash, so a leaked database cannot be used to reset passwords.
 */
@Component
public class AuthTokens {
    public enum Purpose {
        RESET_PASSWORD("reset_password"), VERIFY_EMAIL("verify_email");

        final String value;

        Purpose(String value) {
            this.value = value;
        }
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public AuthTokens(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** Creates a token and invalidates earlier unused tokens of the same purpose for that user. */
    @Transactional
    public String issue(long userId, Purpose purpose, Duration ttl) {
        Instant now = clock.instant();
        jdbc.update("update auth_tokens set used_at = ? where user_id = ? and purpose = ? and used_at is null",
                Timestamp.from(now), userId, purpose.value);
        jdbc.update("delete from auth_tokens where user_id = ? and expires_at < ?", userId, Timestamp.from(now.minus(Duration.ofDays(1))));
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.update("insert into auth_tokens (user_id, purpose, token_hash, created_at, expires_at) values (?, ?, ?, ?, ?)",
                userId, purpose.value, hash(token), Timestamp.from(now), Timestamp.from(now.plus(ttl)));
        return token;
    }

    /** Marks the token used and returns its user, if it is valid, unused and unexpired. Atomic. */
    @Transactional
    public Optional<Long> consume(String token, Purpose purpose) {
        if (token == null || token.isBlank() || token.length() > 100) return Optional.empty();
        Timestamp now = Timestamp.from(clock.instant());
        List<Long> users = jdbc.queryForList("""
                update auth_tokens set used_at = ?
                where token_hash = ? and purpose = ? and used_at is null and expires_at > ?
                returning user_id""", Long.class, now, hash(token), purpose.value, now);
        return users.stream().findFirst();
    }

    /** Whether a token of this purpose was issued to the user within the given period. */
    public boolean issuedWithin(long userId, Purpose purpose, Duration period) {
        Integer count = jdbc.queryForObject("select count(*) from auth_tokens where user_id = ? and purpose = ? and created_at > ?",
                Integer.class, userId, purpose.value, Timestamp.from(clock.instant().minus(period)));
        return count != null && count > 0;
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
