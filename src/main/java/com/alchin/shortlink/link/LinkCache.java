package com.alchin.shortlink.link;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Optional;

/**
 * Read-through cache for redirects so hot links skip the database. Entries are evicted when a
 * link changes (and again after the transaction commits, to avoid re-caching stale data).
 */
@Component
public class LinkCache {
    private final ShortLinkRepository repository;
    private final Cache<String, ResolvedLink> cache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofMinutes(5))
            .build();

    public LinkCache(ShortLinkRepository repository) {
        this.repository = repository;
    }

    public Optional<ResolvedLink> resolve(String code) {
        return Optional.ofNullable(cache.get(code, c -> repository.findByCode(c).map(ResolvedLink::from).orElse(null)));
    }

    public void evict(String code) {
        cache.invalidate(code);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cache.invalidate(code);
                }
            });
        }
    }
}
