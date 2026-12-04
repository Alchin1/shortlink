package com.alchin.shortlink.auth;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;

/**
 * Current session version per user, cached briefly so authenticating a request rarely needs a
 * query. Deleted users map to -1, which matches no token.
 */
@Component
public class SessionVersions {
    static final int DELETED = -1;

    private final JdbcTemplate jdbc;
    private final Cache<Long, Integer> cache = Caffeine.newBuilder()
            .maximumSize(50_000)
            .expireAfterWrite(Duration.ofMinutes(1))
            .build();

    public SessionVersions(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean isCurrent(long userId, int tokenVersion) {
        Integer current = cache.get(userId, id -> {
            List<Integer> rows = jdbc.queryForList("select session_version from users where id = ?", Integer.class, id);
            return rows.isEmpty() ? DELETED : rows.getFirst();
        });
        return current != null && current == tokenVersion;
    }

    /** Forgets the cached version now and again after the surrounding transaction commits. */
    public void invalidate(long userId) {
        cache.invalidate(userId);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cache.invalidate(userId);
                }
            });
        }
    }
}
