package com.alchin.shortlink.analytics;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static com.alchin.shortlink.support.Browser.json;
import static org.junit.jupiter.api.Assertions.*;

class AnalyticsIntegrationTest extends IntegrationTestBase {
    private static final String IPHONE = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1";
    private static final String ANDROID = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    private static Map<String, Long> toMap(JsonNode breakdown) {
        Map<String, Long> map = new HashMap<>();
        breakdown.forEach(row -> map.put(row.get("label").asString(), row.get("value").asLong()));
        return map;
    }

    @Test
    void recordsRealClicksAndExcludesBots() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/tracked");
        String code = owner.get("/api/links/" + id).json().get("code").asString();

        browser().get("/" + code, "Referer", "https://www.google.com/search?q=shortlink");
        browser().header("User-Agent", IPHONE).get("/" + code);
        browser().header("User-Agent", ANDROID).get("/" + code, "Referer", "https://news.ycombinator.com/item?id=1");
        browser().header("User-Agent", "Mozilla/5.0 (compatible; Googlebot/2.1)").get("/" + code);
        browser().header("User-Agent", "Slackbot-LinkExpanding 1.0").get("/" + code);
        awaitClicks(id, 3);

        String zone = "Europe/Berlin";
        Browser.Response response = owner.get("/api/links/" + id + "/analytics?days=7&tz=" + zone);
        assertEquals(200, response.status(), response::toString);
        JsonNode analytics = response.json();
        assertEquals(3, analytics.get("totalClicks").asLong());
        assertEquals(3, analytics.get("clicks").asLong());
        assertEquals(3, analytics.get("visitors").asLong());
        assertEquals(zone, analytics.get("timezone").asString());

        JsonNode series = analytics.get("series");
        assertEquals(7, series.size());
        JsonNode today = series.get(6);
        assertEquals(LocalDate.now(ZoneId.of(zone)).toString(), today.get("date").asString());
        assertEquals(3, today.get("clicks").asLong());
        assertEquals(0, series.get(0).get("clicks").asLong());

        assertEquals(Map.of("google.com", 1L, "news.ycombinator.com", 1L, "Direct", 1L), toMap(analytics.get("referrers")));
        assertEquals(Map.of("Desktop", 1L, "Mobile", 2L), toMap(analytics.get("devices")));
        assertEquals(Map.of("Chrome", 2L, "Safari", 1L), toMap(analytics.get("browsers")));
        assertEquals(Map.of("Windows", 1L, "iOS", 1L, "Android", 1L), toMap(analytics.get("operatingSystems")));
        assertEquals(3, analytics.get("link").get("clickCount").asLong());
        assertNotNull(analytics.get("link").get("lastClickedAt").asString());

        // Nothing identifying is stored.
        Long withRawIp = jdbc.queryForObject("select count(*) from link_clicks where link_id = ? and visitor_hash like '%127.0.0.1%'", Long.class, id);
        assertEquals(0, withRawIp);
    }

    @Test
    void repeatVisitsBySameVisitorCountAsOneUniqueVisitor() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/repeat");
        String code = owner.get("/api/links/" + id).json().get("code").asString();
        Browser visitor = browser();
        for (int i = 0; i < 4; i++) visitor.get("/" + code);
        awaitClicks(id, 4);

        JsonNode analytics = owner.get("/api/links/" + id + "/analytics?days=1").json();
        assertEquals(4, analytics.get("clicks").asLong());
        assertEquals(1, analytics.get("visitors").asLong());
    }

    @Test
    void overviewAggregatesAcrossTheUsersLinksOnly() {
        Browser owner = signedIn();
        long first = createLink(owner, "url", "https://example.com/one");
        long second = createLink(owner, "url", "https://example.com/two");
        createLink(owner, "url", "https://example.com/three");
        String firstCode = owner.get("/api/links/" + first).json().get("code").asString();
        String secondCode = owner.get("/api/links/" + second).json().get("code").asString();
        browser().get("/" + firstCode);
        browser().header("User-Agent", IPHONE).get("/" + firstCode);
        browser().get("/" + secondCode);
        awaitClicks(first, 2);
        awaitClicks(second, 1);

        // Another user's traffic must not leak into this overview.
        Browser other = signedIn();
        long foreign = createLink(other, "url", "https://example.com/foreign");
        browser().get("/" + other.get("/api/links/" + foreign).json().get("code").asString());
        awaitClicks(foreign, 1);

        JsonNode overview = owner.get("/api/stats/overview?days=30&tz=UTC").json();
        assertEquals(3, overview.get("totalLinks").asLong());
        assertEquals(3, overview.get("activeLinks").asLong());
        assertEquals(3, overview.get("totalClicks").asLong());
        assertEquals(3, overview.get("clicks").asLong());
        assertEquals(30, overview.get("series").size());
        assertEquals(2, overview.get("topLinks").size(), "links without clicks are not 'top' links");
        assertEquals(first, overview.get("topLinks").get(0).get("id").asLong());
    }

    @Test
    void rejectsInvalidRanges() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/range");
        assertEquals(400, owner.get("/api/links/" + id + "/analytics?days=0").status());
        assertEquals(400, owner.get("/api/links/" + id + "/analytics?tz=Not/AZone").status());
        assertEquals(400, owner.get("/api/stats/overview?days=abc").status());
    }

    @Test
    void headRequestsAreNotCounted() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/head");
        String code = owner.get("/api/links/" + id).json().get("code").asString();
        assertEquals(302, browser().send("HEAD", "/" + code, null).status());
        browser().get("/" + code);
        awaitClicks(id, 1);
        assertEquals(1, owner.get("/api/links/" + id).json().get("clickCount").asLong());
        assertNotNull(json("x", 1));
    }
}
