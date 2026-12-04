package com.alchin.shortlink.auth;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.alchin.shortlink.support.Browser.json;
import static org.junit.jupiter.api.Assertions.*;

class EmailVerificationIntegrationTest extends IntegrationTestBase {
    private static final String SUBJECT = "Confirm your email for Shortlink";
    private static final Pattern TOKEN = Pattern.compile("/verify-email\\?token=([A-Za-z0-9_-]+)");

    private String token(String email) {
        Matcher m = TOKEN.matcher(mail.awaitLatest(email, SUBJECT).orElseThrow().text());
        assertTrue(m.find());
        return m.group(1);
    }

    @Test
    void signUpSendsAVerificationLinkThatConfirmsTheAddress() {
        String email = uniqueEmail().toLowerCase();
        Browser user = browser();
        Browser.Response registered = user.post("/api/auth/register", json("name", "Vee", "email", email, "password", PASSWORD));
        assertFalse(registered.json().get("emailVerified").asBoolean());
        assertEquals("Confirm your email for Shortlink", mail.awaitLatest(email).orElseThrow().subject());

        Browser.Response verified = browser().post("/api/auth/verify-email", json("token", token(email)));
        assertEquals(200, verified.status(), verified::toString);
        assertTrue(verified.json().get("emailVerified").asBoolean());
        assertTrue(user.get("/api/auth/me").json().get("emailVerified").asBoolean());

        assertEquals(409, user.post("/api/auth/verify-email/send", null).status(), "already verified");
    }

    @Test
    void resendIsThrottledAndReplacesTheOldLink() {
        String email = uniqueEmail().toLowerCase();
        Browser user = browser();
        user.post("/api/auth/register", json("name", "Vee", "email", email, "password", PASSWORD));
        String first = token(email);
        assertEquals(429, user.post("/api/auth/verify-email/send", null).status());

        jdbc.update("update auth_tokens set created_at = created_at - interval '2 minutes' where token_hash = ?", AuthTokens.hash(first));
        assertEquals(202, user.post("/api/auth/verify-email/send", null).status());
        assertEquals(2, mail.sentTo(email, SUBJECT).size());
        assertEquals(400, browser().post("/api/auth/verify-email", json("token", first)).status(), "older link no longer works");
        assertEquals(401, browser().post("/api/auth/verify-email/send", null).status());
    }

    @Test
    void passwordResetAlsoVerifiesTheEmail() {
        String email = uniqueEmail().toLowerCase();
        browser().post("/api/auth/register", json("name", "Vee", "email", email, "password", PASSWORD));
        mail.awaitLatest(email, SUBJECT).orElseThrow();
        browser().post("/api/auth/forgot-password", json("email", email));
        String reset = Pattern.compile("token=([A-Za-z0-9_-]+)")
                .matcher(mail.awaitLatest(email, "Reset your Shortlink password").orElseThrow().text()).results()
                .findFirst().orElseThrow().group(1);
        assertEquals(204, browser().post("/api/auth/reset-password", json("token", reset, "password", "verified-by-reset-1")).status());
        assertNotNull(jdbc.queryForObject("select email_verified_at from users where email = ?", java.sql.Timestamp.class, email));
    }
}
