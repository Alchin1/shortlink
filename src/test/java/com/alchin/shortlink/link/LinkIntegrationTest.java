package com.alchin.shortlink.link;

import com.alchin.shortlink.support.Browser;
import com.alchin.shortlink.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static com.alchin.shortlink.support.Browser.json;
import static org.junit.jupiter.api.Assertions.*;

class LinkIntegrationTest extends IntegrationTestBase {

    private static String alias(String prefix) {
        return prefix + "-" + Long.toString(System.nanoTime(), 36);
    }

    private String code(long id) {
        return jdbc.queryForObject("select code from short_links where id = ?", String.class, id);
    }

    @Test
    void anonymousShortenAndRedirect() {
        Browser.Response created = browser().post("/api/links", json("url", "https://example.com/a/very/long/path?x=1"));
        assertEquals(201, created.status(), created::toString);
        JsonNode body = created.json();
        String code = body.get("code").asString();
        assertEquals(7, code.length());
        assertEquals(baseUrl() + "/" + code, body.get("shortUrl").asString());
        assertEquals("active", body.get("status").asString());

        Browser.Response redirect = browser().get("/" + code);
        assertEquals(302, redirect.status());
        assertEquals("https://example.com/a/very/long/path?x=1", redirect.header("Location"));
        assertEquals("no-store", redirect.header("Cache-Control"));
    }

    @Test
    void unknownCodesReturn404AsJsonOrAppPage() {
        Browser.Response api = browser().get("/doesNotExist1", "Accept", "application/json");
        assertEquals(404, api.status());
        assertEquals("Short link not found.", api.json().get("message").asString());

        Browser.Response page = browser().get("/doesNotExist1", "Accept", "text/html");
        assertEquals(404, page.status());
        assertTrue(page.header("Content-Type").startsWith("text/html"));
    }

    @Test
    void rejectsUnsafeDestinations() {
        for (String url : List.of("ftp://example.com", "http://localhost:8080/x", "http://192.168.0.1", "https://bit.ly/x",
                "javascript:alert(1)", "https://user:pw@example.com", baseUrl() + "/abc1234")) {
            Browser.Response response = browser().post("/api/links", json("url", url));
            assertEquals(400, response.status(), url + " -> " + response);
        }
    }

    @Test
    void aliasesRequireAnAccountAndMustBeUnique() {
        assertEquals(401, browser().post("/api/links", json("url", "https://example.com", "alias", alias("anon"))).status());

        Browser owner = signedIn();
        String alias = alias("promo");
        Browser.Response created = owner.post("/api/links", json("url", "https://example.com/promo", "alias", alias, "title", "Promo"));
        assertEquals(201, created.status());
        assertTrue(created.json().get("customAlias").asBoolean());
        assertEquals("Promo", created.json().get("title").asString());
        assertEquals(302, browser().get("/" + alias).status());

        assertEquals(409, signedIn().post("/api/links", json("url", "https://example.com", "alias", alias)).status());
        assertEquals(400, owner.post("/api/links", json("url", "https://example.com", "alias", "dashboard")).status());
        assertEquals(400, owner.post("/api/links", json("url", "https://example.com", "alias", "no spaces")).status());
    }

    @Test
    void rejectsExpirationInThePast() {
        Browser.Response response = browser().post("/api/links",
                json("url", "https://example.com", "expiresAt", Instant.now().minus(1, ChronoUnit.HOURS).toString()));
        assertEquals(400, response.status());
    }

    @Test
    void expiredAndDisabledLinksReturn410() {
        Browser owner = signedIn();
        long expiring = createLink(owner, "url", "https://example.com/soon",
                "expiresAt", Instant.now().plus(1, ChronoUnit.HOURS).toString());
        jdbc.update("update short_links set expires_at = now() - interval '1 minute' where id = ?", expiring);
        assertEquals(410, browser().get("/" + code(expiring), "Accept", "application/json").status());

        long disabled = createLink(owner, "url", "https://example.com/off");
        String disabledCode = code(disabled);
        assertEquals(302, browser().get("/" + disabledCode).status()); // also warms the cache
        Browser.Response update = owner.put("/api/links/" + disabled, json("url", "https://example.com/off", "active", false));
        assertEquals(200, update.status(), update::toString);
        assertEquals("disabled", update.json().get("status").asString());
        assertEquals(410, browser().get("/" + disabledCode).status());
    }

    @Test
    void editingDestinationAndAliasTakesEffectImmediately() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/v1");
        String oldCode = code(id);
        assertEquals("https://example.com/v1", browser().get("/" + oldCode).header("Location"));

        String newAlias = alias("moved");
        Browser.Response updated = owner.put("/api/links/" + id,
                json("url", "https://example.com/v2", "alias", newAlias, "title", "Moved", "active", true));
        assertEquals(200, updated.status(), updated::toString);
        assertEquals(newAlias, updated.json().get("code").asString());

        assertEquals("https://example.com/v2", browser().get("/" + newAlias).header("Location"));
        assertEquals(404, browser().get("/" + oldCode).status());
    }

    @Test
    void usersCannotSeeOrChangeOtherUsersLinks() {
        Browser alice = signedIn();
        Browser mallory = signedIn();
        long id = createLink(alice, "url", "https://example.com/private");

        assertEquals(404, mallory.get("/api/links/" + id).status());
        assertEquals(404, mallory.put("/api/links/" + id, json("url", "https://evil.example.org", "active", true)).status());
        assertEquals(404, mallory.delete("/api/links/" + id, null).status());
        assertEquals(404, mallory.get("/api/links/" + id + "/analytics").status());
        assertEquals(0, mallory.get("/api/links").json().get("totalItems").asLong());
        assertEquals(200, alice.get("/api/links/" + id).status());
    }

    @Test
    void deleteRemovesLinkAndRedirect() {
        Browser owner = signedIn();
        long id = createLink(owner, "url", "https://example.com/bye");
        String code = code(id);
        assertEquals(302, browser().get("/" + code).status());
        assertEquals(204, owner.delete("/api/links/" + id, null).status());
        assertEquals(404, owner.get("/api/links/" + id).status());
        assertEquals(404, browser().get("/" + code).status());
    }

    @Test
    void listSupportsSearchFilterSortAndPagination() {
        Browser owner = signedIn();
        String tag = Long.toString(System.nanoTime(), 36);
        long docs = createLink(owner, "url", "https://docs.example.com/" + tag, "title", "Documentation");
        long blog = createLink(owner, "url", "https://blog.example.com/post", "alias", "blog-" + tag);
        long shop = createLink(owner, "url", "https://shop.example.com", "title", "Shop");
        owner.put("/api/links/" + shop, json("url", "https://shop.example.com", "title", "Shop", "active", false));
        jdbc.update("update short_links set click_count = 5 where id = ?", blog);

        assertEquals(3, owner.get("/api/links").json().get("totalItems").asLong());
        assertEquals(List.of(docs), ids(owner.get("/api/links?q=documentation")));
        assertEquals(List.of(docs), ids(owner.get("/api/links?q=docs.example")));
        assertEquals(List.of(blog), ids(owner.get("/api/links?q=BLOG-" + tag)));
        assertEquals(List.of(shop), ids(owner.get("/api/links?status=disabled")));
        assertEquals(2, owner.get("/api/links?status=active").json().get("totalItems").asLong());
        assertEquals(blog, ids(owner.get("/api/links?sort=clicks")).get(0));
        assertEquals(List.of(shop, blog, docs), ids(owner.get("/api/links?sort=newest")));
        assertEquals(List.of(docs, blog, shop), ids(owner.get("/api/links?sort=oldest")));

        JsonNode page = owner.get("/api/links?size=2&page=1").json();
        assertEquals(1, page.get("items").size());
        assertEquals(2, page.get("totalPages").asInt());

        assertEquals(400, owner.get("/api/links?status=bogus").status());
        assertEquals(400, owner.get("/api/links?sort=bogus").status());
        assertEquals(0, owner.get("/api/links?q=%25").json().get("totalItems").asLong(), "LIKE wildcards are escaped");
    }

    private static List<Long> ids(Browser.Response response) {
        List<Long> ids = new ArrayList<>();
        response.json().get("items").forEach(item -> ids.add(item.get("id").asLong()));
        return ids;
    }

    @Test
    void qrCodesArePngOrSvg() {
        String code = browser().post("/api/links", json("url", "https://example.com/qr")).json().get("code").asString();

        Browser.Response png = browser().get("/api/qr/" + code + "?size=256");
        assertEquals(200, png.status());
        assertEquals("image/png", png.header("Content-Type"));
        assertEquals((byte) 0x89, png.bytes()[0]);
        assertEquals('P', png.bytes()[1]);

        Browser.Response svg = browser().get("/api/qr/" + code + "?format=svg&download=true");
        assertTrue(svg.header("Content-Type").startsWith("image/svg+xml"));
        assertTrue(svg.body().startsWith("<svg"));
        assertTrue(svg.header("Content-Disposition").contains("shortlink-" + code + ".svg"));

        assertEquals(404, browser().get("/api/qr/nope404").status());
        assertEquals(400, browser().get("/api/qr/" + code + "?format=gif").status());
        assertEquals(400, browser().get("/api/qr/" + code + "?size=99999").status());
    }

    @Test
    void responsesCarrySecurityHeaders() {
        Browser.Response response = browser().get("/api/auth/me");
        assertNotNull(response.header("Content-Security-Policy"));
        assertTrue(response.header("Permissions-Policy").contains("camera=()"));
        assertEquals("same-origin", response.header("Cross-Origin-Opener-Policy"));
        assertEquals("nosniff", response.header("X-Content-Type-Options"));
        assertEquals("DENY", response.header("X-Frame-Options"));
    }

    @Test
    void openApiDocumentIsPublished() {
        Browser.Response docs = browser().get("/api/openapi.json");
        assertEquals(200, docs.status());
        JsonNode paths = docs.json().get("paths");
        assertTrue(paths.has("/api/links"));
        assertTrue(paths.has("/api/links/{id}/analytics"));
        assertTrue(paths.has("/api/auth/login"));
        assertEquals(200, browser().get("/actuator/health").status());
    }

    @Test
    void qrCodesAcceptStyleOptionsAndRejectBadOnes() {
        long id = createLink(signedIn(), "url", "https://example.com/qr-style");
        String code = code(id);
        Browser.Response svg = browser().get("/api/qr/" + code + "?format=svg&fg=7c2d12&bg=fff7ed&margin=4&ecc=H");
        assertEquals(200, svg.status());
        assertTrue(svg.body().contains("#7c2d12") && svg.body().contains("#fff7ed"));
        assertEquals(400, browser().get("/api/qr/" + code + "?format=svg&fg=eeeeee").status());
        assertEquals(400, browser().get("/api/qr/" + code + "?format=svg&fg=%22%3E%3Cscript%3E").status());
    }
}
