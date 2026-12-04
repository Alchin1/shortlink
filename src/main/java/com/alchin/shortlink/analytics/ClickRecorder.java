package com.alchin.shortlink.analytics;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Component
public class ClickRecorder {
    private static final Logger log = LoggerFactory.getLogger(ClickRecorder.class);
    private final JdbcTemplate jdbc;

    public ClickRecorder(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Persists a click asynchronously: an atomic counter update plus one analytics row. */
    @Async("clickExecutor")
    @Transactional
    public void record(ClickEvent event) {
        OffsetDateTime at = OffsetDateTime.ofInstant(event.at(), ZoneOffset.UTC);
        try {
            int updated = jdbc.update(
                    "update short_links set click_count = click_count + 1, last_clicked_at = ? where id = ?",
                    at, event.linkId());
            if (updated == 0) return; // link was deleted meanwhile
            jdbc.update("""
                            insert into link_clicks (link_id, clicked_at, referrer_host, browser, os, device, visitor_hash)
                            values (?, ?, ?, ?, ?, ?, ?)""",
                    event.linkId(), at, event.referrerHost(), event.browser(), event.os(), event.device(), event.visitorHash());
        } catch (DataAccessException e) {
            log.warn("Could not record click for link {}: {}", event.linkId(), e.getMessage());
            throw e;
        }
    }
}
