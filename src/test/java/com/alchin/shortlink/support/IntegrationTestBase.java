package com.alchin.shortlink.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Boots the full application on a random port against a real PostgreSQL in Docker. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.jwt.secret=integration-test-secret-integration-test-secret",
        "app.rate-limit.enabled=false",
        "app.base-url="
})
@Import(IntegrationTestBase.MailCapture.class)
public abstract class IntegrationTestBase {
    @TestConfiguration
    static class MailCapture {
        @Bean
        @Primary
        RecordingMailTransport recordingMailTransport() {
            return new RecordingMailTransport();
        }
    }

    @Autowired
    protected RecordingMailTransport mail;

    protected static final String PASSWORD = "correct-horse-42";

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    protected Environment environment;

    @Autowired
    protected JdbcTemplate jdbc;

    protected String baseUrl() {
        return "http://localhost:" + environment.getProperty("local.server.port");
    }

    protected Browser browser() {
        return new Browser(baseUrl());
    }

    protected static String uniqueEmail() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@Example.com";
    }

    /** Registers a new account and returns a browser holding its session cookie. */
    protected Browser signedIn() {
        Browser browser = browser();
        Browser.Response response = browser.post("/api/auth/register",
                Browser.json("name", "Test User", "email", uniqueEmail(), "password", PASSWORD));
        assertEquals(201, response.status(), response::toString);
        return browser;
    }

    protected long createLink(Browser browser, Object... fields) {
        Browser.Response response = browser.post("/api/links", Browser.json(fields));
        assertEquals(201, response.status(), response::toString);
        return response.json().get("id").asLong();
    }

    /** Click recording is asynchronous; wait until the expected count is persisted. */
    protected void awaitClicks(long linkId, long expected) {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(10));
        long count = -1;
        while (Instant.now().isBefore(deadline)) {
            count = jdbc.queryForObject("select click_count from short_links where id = ?", Long.class, linkId);
            Long rows = jdbc.queryForObject("select count(*) from link_clicks where link_id = ?", Long.class, linkId);
            if (count == expected && rows == expected) return;
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        assertEquals(expected, count, "click count for link " + linkId);
    }
}
