package com.alchin.shortlink.auth;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static com.alchin.shortlink.support.Browser.json;
import static org.junit.jupiter.api.Assertions.*;

class AuthIntegrationTest extends IntegrationTestBase {

    @Test
    void registerStartsAnHttpOnlySessionAndNormalizesEmail() {
        Browser browser = browser();
        String email = uniqueEmail();
        Browser.Response response = browser.post("/api/auth/register", json("name", " Ada ", "email", email, "password", PASSWORD));
        assertEquals(201, response.status(), response::toString);
        String setCookie = response.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("sl_session=")).findFirst().orElseThrow();
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Lax"));
        assertFalse(response.body().contains("password"), "password hashes must never be returned");

        JsonNode me = browser.get("/api/auth/me").json();
        assertEquals(email.toLowerCase(), me.get("email").asString());
        assertEquals("Ada", me.get("name").asString());
        String hash = jdbc.queryForObject("select password_hash from users where email = ?", String.class, email.toLowerCase());
        assertTrue(hash.startsWith("$2"), "passwords are stored as bcrypt hashes");
    }

    @Test
    void rejectsDuplicateEmailsCaseInsensitively() {
        String email = uniqueEmail();
        assertEquals(201, browser().post("/api/auth/register", json("name", "A", "email", email, "password", PASSWORD)).status());
        Browser.Response again = browser().post("/api/auth/register", json("name", "B", "email", email.toUpperCase(), "password", PASSWORD));
        assertEquals(409, again.status());
    }

    @Test
    void validatesRegistrationInput() {
        Browser.Response weak = browser().post("/api/auth/register", json("name", "A", "email", uniqueEmail(), "password", "password"));
        assertEquals(400, weak.status());
        assertTrue(weak.json().get("message").asString().contains("number"));

        Browser.Response shortPw = browser().post("/api/auth/register", json("name", "A", "email", uniqueEmail(), "password", "a1"));
        assertEquals(400, shortPw.status());
        assertTrue(shortPw.json().get("errors").has("password"));

        Browser.Response badEmail = browser().post("/api/auth/register", json("name", "A", "email", "nope", "password", PASSWORD));
        assertEquals(400, badEmail.status());
        assertTrue(badEmail.json().get("errors").has("email"));

        assertEquals(400, browser().post("/api/auth/register", "{not json").status());
    }

    @Test
    void loginChecksCredentials() {
        String email = uniqueEmail();
        browser().post("/api/auth/register", json("name", "A", "email", email, "password", PASSWORD));

        Browser.Response wrong = browser().post("/api/auth/login", json("email", email, "password", "wrong-password-1"));
        assertEquals(401, wrong.status());
        assertEquals("Invalid email or password.", wrong.json().get("message").asString());
        assertEquals(401, browser().post("/api/auth/login", json("email", "nobody@example.com", "password", PASSWORD)).status());

        Browser browser = browser();
        assertEquals(200, browser.post("/api/auth/login", json("email", email.toUpperCase(), "password", PASSWORD)).status());
        assertEquals(200, browser.get("/api/auth/me").status());
    }

    @Test
    void protectedEndpointsRequireAuthentication() {
        Browser anonymous = browser();
        assertEquals(401, anonymous.get("/api/auth/me").status());
        assertEquals(401, anonymous.get("/api/links").status());
        assertEquals(401, anonymous.get("/api/stats/overview").status());
        assertEquals(401, anonymous.get("/api/links/1/analytics").status());
    }

    @Test
    void cookieSessionsRequireCsrfTokenForWrites() {
        Browser browser = signedIn();
        Browser.Response blocked = browser.withoutCsrf().post("/api/links", json("url", "https://example.com"));
        assertEquals(403, blocked.status());
        assertTrue(blocked.json().get("message").asString().contains("security token"));

        Browser.Response forged = browser.post("/api/links", json("url", "https://example.com"), "X-XSRF-TOKEN", "forged");
        assertEquals(403, forged.status());
    }

    @Test
    void bearerTokensWorkForApiClientsWithoutCsrf() {
        String email = uniqueEmail();
        browser().post("/api/auth/register", json("name", "A", "email", email, "password", PASSWORD));
        Browser.Response tokenResponse = browser().post("/api/auth/token", json("email", email, "password", PASSWORD));
        assertEquals(200, tokenResponse.status());
        String token = tokenResponse.json().get("accessToken").asString();

        Browser api = browser().withoutCsrf().header("Authorization", "Bearer " + token);
        assertEquals(201, api.post("/api/links", json("url", "https://example.com/api", "alias", "api-" + System.nanoTime() % 100000)).status());
        assertEquals(1, api.get("/api/links").json().get("totalItems").asLong());

        assertEquals(401, browser().header("Authorization", "Bearer not-a-token").get("/api/auth/me").status());
    }

    @Test
    void invalidSessionCookieDoesNotBlockPublicEndpoints() {
        Browser browser = browser().addCookie("sl_session", "stale.invalid.token");
        browser.get("/api/auth/me"); // obtains the XSRF-TOKEN cookie like the SPA does on load
        Browser.Response created = browser.post("/api/links", json("url", "https://example.com/public"));
        assertEquals(201, created.status(), created::toString);
    }

    @Test
    void logoutClearsTheSession() {
        Browser browser = signedIn();
        assertEquals(204, browser.post("/api/auth/logout", null).status());
        assertEquals(401, browser.get("/api/auth/me").status());
    }

    @Test
    void deletingAccountRemovesUserLinksAndClicks() {
        Browser browser = signedIn();
        long linkId = createLink(browser, "url", "https://example.com/doomed");
        String code = jdbc.queryForObject("select code from short_links where id = ?", String.class, linkId);
        browser().get("/" + code);
        awaitClicks(linkId, 1);

        assertEquals(400, browser.delete("/api/auth/me", json("password", "wrong-password-1")).status());
        assertEquals(204, browser.delete("/api/auth/me", json("password", PASSWORD)).status());

        assertEquals(0, jdbc.queryForObject("select count(*) from short_links where id = ?", Long.class, linkId));
        assertEquals(0, jdbc.queryForObject("select count(*) from link_clicks where link_id = ?", Long.class, linkId));
        assertEquals(401, browser.get("/api/auth/me").status());
    }

    @Test
    void exposesPublicFeatureFlags() {
        Browser.Response config = browser().get("/api/config");
        assertEquals(200, config.status());
        assertTrue(config.json().get("emailEnabled").asBoolean(), "tests run with a mail transport");
    }

    @Test
    void repeatedWrongPasswordsLockTheAccountEvenAcrossAddresses() {
        String email = uniqueEmail();
        assertEquals(201, browser().post("/api/auth/register", json("name", "Lock", "email", email, "password", PASSWORD)).status());
        for (int i = 0; i < 10; i++) {
            // A fresh client each time, as an attacker rotating IPs would look to the per-IP limit.
            assertEquals(401, browser().post("/api/auth/login", json("email", email, "password", "guess-" + i)).status());
        }
        Browser.Response locked = browser().post("/api/auth/login", json("email", email, "password", PASSWORD));
        assertEquals(429, locked.status(), "even the right password is refused while locked");
        assertEquals(429, browser().post("/api/auth/token", json("email", email.toUpperCase(), "password", PASSWORD)).status());
        assertEquals(401, browser().post("/api/auth/login", json("email", uniqueEmail(), "password", "wrong-1")).status(),
                "other accounts are not locked");
    }
}
