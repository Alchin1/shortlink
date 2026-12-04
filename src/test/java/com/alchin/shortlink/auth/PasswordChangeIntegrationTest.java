package com.alchin.shortlink.auth;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static com.alchin.shortlink.support.Browser.json;
import static org.junit.jupiter.api.Assertions.*;

class PasswordChangeIntegrationTest extends IntegrationTestBase {

    private Browser register(String email) {
        Browser browser = browser();
        assertEquals(201, browser.post("/api/auth/register", json("name", "Pat", "email", email, "password", PASSWORD)).status());
        return browser;
    }

    @Test
    void changingThePasswordSignsOutOtherSessionsButKeepsThisOne() {
        String email = uniqueEmail();
        Browser laptop = register(email);
        Browser phone = browser();
        assertEquals(200, phone.post("/api/auth/login", json("email", email, "password", PASSWORD)).status());
        String bearer = browser().post("/api/auth/token", json("email", email, "password", PASSWORD)).json().get("accessToken").asString();
        assertEquals(200, browser().withoutCsrf().get("/api/auth/me", "Authorization", "Bearer " + bearer).status());

        Browser.Response changed = laptop.put("/api/auth/password",
                json("currentPassword", PASSWORD, "newPassword", "brand-new-pass-7"));
        assertEquals(200, changed.status(), changed::toString);

        assertEquals(200, laptop.get("/api/auth/me").status(), "the session that changed the password stays signed in");
        assertEquals(401, phone.get("/api/auth/me").status(), "other browser sessions are signed out");
        assertEquals(401, browser().withoutCsrf().get("/api/auth/me", "Authorization", "Bearer " + bearer).status(),
                "old API tokens stop working");
        assertEquals(401, browser().post("/api/auth/login", json("email", email, "password", PASSWORD)).status());
        assertEquals(200, browser().post("/api/auth/login", json("email", email, "password", "brand-new-pass-7")).status());
    }

    @Test
    void validatesTheCurrentAndNewPassword() {
        Browser user = register(uniqueEmail());
        assertEquals(400, user.put("/api/auth/password", json("currentPassword", "wrong-pass-1", "newPassword", "another-pass-2")).status());
        assertEquals(400, user.put("/api/auth/password", json("currentPassword", PASSWORD, "newPassword", "short1")).status());
        assertEquals(400, user.put("/api/auth/password", json("currentPassword", PASSWORD, "newPassword", "nodigitshere")).status());
        assertEquals(400, user.put("/api/auth/password", json("currentPassword", PASSWORD, "newPassword", PASSWORD)).status());
        assertEquals(401, browser().put("/api/auth/password", json("currentPassword", PASSWORD, "newPassword", "another-pass-2")).status());
    }

    @Test
    void tokensOfDeletedAccountsAreRejectedImmediately() {
        String email = uniqueEmail();
        Browser user = register(email);
        String bearer = browser().post("/api/auth/token", json("email", email, "password", PASSWORD)).json().get("accessToken").asString();
        assertEquals(204, user.delete("/api/auth/me", json("password", PASSWORD)).status());
        assertEquals(401, browser().withoutCsrf().get("/api/links", "Authorization", "Bearer " + bearer).status());
    }
}
