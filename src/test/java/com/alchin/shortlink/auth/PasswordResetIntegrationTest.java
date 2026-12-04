package com.alchin.shortlink.auth;

import com.alchin.shortlink.mail.MailMessage;
import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.alchin.shortlink.support.Browser.json;
import static org.junit.jupiter.api.Assertions.*;

class PasswordResetIntegrationTest extends IntegrationTestBase {
    private static final String SUBJECT = "Reset your Shortlink password";
    private static final Pattern TOKEN = Pattern.compile("/reset-password\\?token=([A-Za-z0-9_-]+)");

    private String register(String email) {
        assertEquals(201, browser().post("/api/auth/register", json("name", "Robin", "email", email, "password", PASSWORD)).status());
        return email.toLowerCase();
    }

    private String tokenFrom(MailMessage message) {
        Matcher m = TOKEN.matcher(message.text());
        assertTrue(m.find(), message.text());
        return m.group(1);
    }

    @Test
    void resetLinkSetsANewPasswordOnceAndSignsOutSessions() {
        String email = register(uniqueEmail());
        Browser session = browser();
        assertEquals(200, session.post("/api/auth/login", json("email", email, "password", PASSWORD)).status());

        assertEquals(202, browser().post("/api/auth/forgot-password", json("email", email.toUpperCase())).status());
        MailMessage message = mail.awaitLatest(email, SUBJECT).orElseThrow();
        assertEquals("Reset your Shortlink password", message.subject());
        assertTrue(message.html().contains("Reset password"));
        String token = tokenFrom(message);
        assertTrue(message.text().startsWith("Hi Robin"));
        assertTrue(message.text().contains(baseUrl() + "/reset-password?token="));
        assertEquals(64, jdbc.queryForObject("select length(token_hash) from auth_tokens where purpose = 'reset_password' "
                + "and user_id = (select id from users where email = ?)", Integer.class, email));

        assertEquals(400, browser().post("/api/auth/reset-password", json("token", token, "password", "weakpassword")).status());
        assertEquals(204, browser().post("/api/auth/reset-password", json("token", token, "password", "after-reset-77")).status());
        assertEquals(400, browser().post("/api/auth/reset-password", json("token", token, "password", "second-try-88")).status(),
                "tokens are single-use");

        assertEquals(401, session.get("/api/auth/me").status(), "existing sessions are signed out");
        assertEquals(401, browser().post("/api/auth/login", json("email", email, "password", PASSWORD)).status());
        assertEquals(200, browser().post("/api/auth/login", json("email", email, "password", "after-reset-77")).status());
    }

    @Test
    void unknownEmailsGetTheSameResponseAndNoMail() {
        String email = "nobody-" + System.nanoTime() + "@example.com";
        assertEquals(202, browser().post("/api/auth/forgot-password", json("email", email)).status());
        assertTrue(mail.awaitLatest(email, SUBJECT).isEmpty());
    }

    @Test
    void repeatedRequestsAreThrottledAndOnlyTheLatestTokenWorks() {
        String email = register(uniqueEmail());
        assertEquals(202, browser().post("/api/auth/forgot-password", json("email", email)).status());
        String first = tokenFrom(mail.awaitLatest(email, SUBJECT).orElseThrow());
        assertEquals(202, browser().post("/api/auth/forgot-password", json("email", email)).status());
        assertEquals(1, mail.sentTo(email, SUBJECT).size(), "a second email within a minute is not sent");

        jdbc.update("update auth_tokens set created_at = created_at - interval '2 minutes' where token_hash = ?", AuthTokens.hash(first));
        assertEquals(202, browser().post("/api/auth/forgot-password", json("email", email)).status());
        String second = tokenFrom(mail.awaitLatest(email, SUBJECT).filter(m -> !m.text().contains(first)).orElseThrow());
        assertEquals(400, browser().post("/api/auth/reset-password", json("token", first, "password", "replaced-99")).status());
        assertEquals(204, browser().post("/api/auth/reset-password", json("token", second, "password", "replaced-99")).status());
    }

    @Test
    void expiredAndBogusTokensAreRejected() {
        String email = register(uniqueEmail());
        browser().post("/api/auth/forgot-password", json("email", email));
        String token = tokenFrom(mail.awaitLatest(email, SUBJECT).orElseThrow());
        jdbc.update("update auth_tokens set expires_at = now() - interval '1 second' where token_hash = ?", AuthTokens.hash(token));
        assertEquals(400, browser().post("/api/auth/reset-password", json("token", token, "password", "too-late-123")).status());
        assertEquals(400, browser().post("/api/auth/reset-password", json("token", "made-up-token", "password", "too-late-123")).status());
    }
}
