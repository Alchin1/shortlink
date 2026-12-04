package com.alchin.shortlink.link;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static com.alchin.shortlink.support.Browser.json;
import static org.junit.jupiter.api.Assertions.*;

class PasswordLinkIntegrationTest extends IntegrationTestBase {

    private String code(long id) {
        return jdbc.queryForObject("select code from short_links where id = ?", String.class, id);
    }

    @Test
    void protectedLinksAskForThePasswordBeforeRedirecting() {
        Browser owner = signedIn();
        Browser.Response created = owner.post("/api/links", json("url", "https://example.com/private", "password", "open-sesame"));
        assertEquals(201, created.status(), created::toString);
        assertTrue(created.json().get("passwordProtected").asBoolean());
        assertFalse(created.body().contains("open-sesame"));
        long id = created.json().get("id").asLong();
        String code = code(id);

        Browser.Response page = browser().get("/" + code, "Accept", "text/html");
        assertEquals(302, page.status());
        assertEquals("/unlock/" + code, page.header("Location"));

        Browser.Response api = browser().get("/" + code, "Accept", "application/json");
        assertEquals(401, api.status());
        assertTrue(api.json().get("passwordRequired").asBoolean());

        assertEquals(200, browser().get("/unlock/" + code, "Accept", "text/html").status());

        Browser visitor = browser().header("User-Agent", Browser.CHROME_WINDOWS);
        assertEquals(401, visitor.post("/api/unlock/" + code, json("password", "wrong")).status());
        assertEquals(400, visitor.post("/api/unlock/" + code, json("password", "")).status());
        Browser.Response unlocked = visitor.post("/api/unlock/" + code,
                json("password", "open-sesame", "referrer", "https://news.ycombinator.com/item?id=1"));
        assertEquals(200, unlocked.status(), unlocked::toString);
        assertEquals("https://example.com/private", unlocked.json().get("url").asString());

        awaitClicks(id, 1);
        assertEquals("news.ycombinator.com",
                jdbc.queryForObject("select referrer_host from link_clicks where link_id = ?", String.class, id));
    }

    @Test
    void ownersCanRemoveThePassword() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/p", "password", "letmein");
        String code = code(id);
        Browser.Response updated = owner.put("/api/links/" + id,
                json("url", "https://example.com/p", "removePassword", true));
        assertEquals(200, updated.status(), updated::toString);
        assertFalse(updated.json().get("passwordProtected").asBoolean());
        Browser.Response redirect = browser().get("/" + code, "Accept", "text/html");
        assertEquals(302, redirect.status());
        assertEquals("https://example.com/p", redirect.header("Location"));
    }

    @Test
    void anonymousLinksCannotHaveAPasswordAndUnknownCodesAre404() {
        assertEquals(401, browser().post("/api/links", json("url", "https://example.com", "password", "secret")).status());
        assertEquals(404, browser().post("/api/unlock/nope-nope", json("password", "x")).status());
    }
}
