package com.alchin.shortlink.analytics;

import com.alchin.shortlink.analytics.AnalyticsDtos.Breakdown;
import com.alchin.shortlink.analytics.AnalyticsDtos.DailyPoint;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class AnalyticsRepository {

    /** Which clicks to aggregate: one link, or every link a user owns. */
    public enum Scope {
        LINK("c.link_id = :id"),
        OWNER("c.link_id in (select l.id from short_links l where l.owner_id = :id)");

        final String clause;

        Scope(String clause) {
            this.clause = clause;
        }
    }

    /** Whitelisted breakdown columns; never built from user input. */
    public enum Dimension {
        REFERRER("referrer_host", "Direct"),
        BROWSER("browser", "Unknown"),
        OS("os", "Unknown"),
        DEVICE("device", "Unknown");

        final String column;
        final String fallback;

        Dimension(String column, String fallback) {
            this.column = column;
            this.fallback = fallback;
        }
    }

    private final NamedParameterJdbcTemplate jdbc;

    public AnalyticsRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<DailyPoint> daily(Scope scope, long id, Instant from, String zone) {
        String sql = """
                select (c.clicked_at at time zone :tz)::date as day,
                       count(*) as clicks,
                       count(distinct c.visitor_hash) as visitors
                from link_clicks c
                where %s and c.clicked_at >= :from
                group by 1
                order by 1""".formatted(scope.clause);
        return jdbc.query(sql, params(id, from).addValue("tz", zone), (rs, i) -> new DailyPoint(
                rs.getObject("day", LocalDate.class), rs.getLong("clicks"), rs.getLong("visitors")));
    }

    public List<Breakdown> breakdown(Scope scope, long id, Instant from, Dimension dimension, int limit) {
        String sql = """
                select coalesce(c.%s, :fallback) as label, count(*) as value
                from link_clicks c
                where %s and c.clicked_at >= :from
                group by 1
                order by 2 desc, 1
                limit :limit""".formatted(dimension.column, scope.clause);
        return jdbc.query(sql, params(id, from).addValue("fallback", dimension.fallback).addValue("limit", limit),
                (rs, i) -> new Breakdown(rs.getString("label"), rs.getLong("value")));
    }

    /** One recorded click as exported to CSV (no visitor hash or other identifiers). */
    public record ClickRow(java.time.LocalDateTime time, String referrer, String browser, String os, String device) {}

    /** Streams individual clicks of one link, newest first, with times in the given zone. */
    public void clicks(long linkId, Instant from, String zone, int limit, java.util.function.Consumer<ClickRow> sink) {
        String sql = """
                select (c.clicked_at at time zone :tz) as local_time, c.referrer_host, c.browser, c.os, c.device
                from link_clicks c
                where c.link_id = :id and c.clicked_at >= :from
                order by c.clicked_at desc
                limit :limit""";
        jdbc.query(sql, params(linkId, from).addValue("tz", zone).addValue("limit", limit), rs -> {
            sink.accept(new ClickRow(rs.getObject("local_time", java.time.LocalDateTime.class),
                    rs.getString("referrer_host"), rs.getString("browser"), rs.getString("os"), rs.getString("device")));
        });
    }

    private static MapSqlParameterSource params(long id, Instant from) {
        return new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("from", OffsetDateTime.ofInstant(from, ZoneOffset.UTC));
    }
}
