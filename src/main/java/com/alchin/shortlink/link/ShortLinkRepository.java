package com.alchin.shortlink.link;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ShortLinkRepository extends JpaRepository<ShortLink, Long>, JpaSpecificationExecutor<ShortLink> {
    Optional<ShortLink> findByCode(String code);

    boolean existsByCode(String code);

    Optional<ShortLink> findByIdAndOwnerId(Long id, Long ownerId);

    long countByOwnerId(Long ownerId);

    @Query("""
            select count(l) from ShortLink l
            where l.ownerId = :ownerId and l.active = true and (l.expiresAt is null or l.expiresAt > :now)""")
    long countActiveByOwnerId(Long ownerId, Instant now);

    @Query("select coalesce(sum(l.clickCount), 0) from ShortLink l where l.ownerId = :ownerId")
    long sumClicksByOwnerId(Long ownerId);

    List<ShortLink> findTop5ByOwnerIdAndClickCountGreaterThanOrderByClickCountDescCreatedAtDesc(Long ownerId, long minClicks);
}
