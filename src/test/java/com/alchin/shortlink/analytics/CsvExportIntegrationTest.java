package com.alchin.shortlink.analytics;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class CsvExportIntegrationTest extends IntegrationTestBase {

    @Test
    void exportsDailyAndPerClickCsv() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/csv");
        String code = jdbc.queryForObject("select code from short_links where id = ?", String.class, id);
        Browser visitor = browser().header("User-Agent", Browser.CHROME_WINDOWS);
        visitor.get("/" + code, "Referer", "https://www.reddit.com/r/test");
        visitor.get("/" + code);
        awaitClicks(id, 2);

        Browser.Response daily = owner.get("/api/links/" + id + "/analytics.csv?days=7&tz=UTC");
        assertEquals(200, daily.status(), daily::toString);
        assertTrue(daily.header("Content-Type").startsWith("text/csv"));
        assertTrue(daily.header("Content-Disposition").contains("attachment"));
        assertTrue(daily.header("Content-Disposition").contains("shortlink-" + code + "-daily-7d.csv"));
        String[] lines = daily.body().split("\r\n");
        assertEquals("date,clicks,unique_visitors", lines[0]);
        assertEquals(8, lines.length, "header plus one row per day");
        assertEquals(LocalDate.now(ZoneOffset.UTC) + ",2,1", lines[7]);

        Browser.Response clicks = owner.get("/api/links/" + id + "/analytics.csv?days=7&dataset=clicks");
        assertEquals(200, clicks.status());
        String[] rows = clicks.body().split("\r\n");
        assertEquals("time (UTC),referrer,browser,os,device", rows[0]);
        assertEquals(3, rows.length);
        assertTrue(clicks.body().contains(",reddit.com,Chrome,Windows,Desktop"), clicks.body());
        assertTrue(clicks.body().contains(",Direct,Chrome,Windows,Desktop"), clicks.body());
    }

    @Test
    void exportIsPrivateAndValidated() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/private-csv");
        assertEquals(401, browser().get("/api/links/" + id + "/analytics.csv").status());
        assertEquals(404, signedIn().get("/api/links/" + id + "/analytics.csv").status());
        assertEquals(400, owner.get("/api/links/" + id + "/analytics.csv?dataset=secrets").status());
        assertEquals(400, owner.get("/api/links/" + id + "/analytics.csv?days=0").status());
    }
}
