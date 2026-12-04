package com.alchin.shortlink.link;

import com.alchin.shortlink.common.ApiException;
import com.alchin.shortlink.link.LinkDtos.CreateLinkRequest;
import com.alchin.shortlink.link.LinkDtos.UpdateLinkRequest;
import com.alchin.shortlink.safety.SafeBrowsingClient;
import com.alchin.shortlink.safety.UrlSafetyService;
import com.alchin.shortlink.support.TestProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShortLinkServiceTest {
    private static final Instant NOW = Instant.parse("2026-06-01T12:00:00Z");

    @Mock ShortLinkRepository repository;
    @Mock LinkCache cache;
    ShortLinkService service;

    @BeforeEach
    void setUp() {
        var props = TestProperties.defaults();
        var safety = new UrlSafetyService(props, new SafeBrowsingClient(props));
        service = new ShortLinkService(repository, new CodeGenerator(), safety, cache,
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void saveReturnsArgument() {
        when(repository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsAnonymousLinkWithGeneratedCode() {
        when(repository.existsByCode(anyString())).thenReturn(false);
        saveReturnsArgument();
        ShortLink link = service.create(null, new CreateLinkRequest("https://example.com/page", null, "ignored", null), "localhost");
        assertEquals("https://example.com/page", link.getOriginalUrl());
        assertEquals(ShortLinkService.GENERATED_CODE_LENGTH, link.getCode().length());
        assertTrue(link.getCode().matches("[A-Za-z0-9]+"));
        assertNull(link.getOwnerId());
        assertNull(link.getTitle(), "anonymous links do not keep a title");
        assertFalse(link.isCustomAlias());
    }

    @Test
    void retriesWhenGeneratedCodeCollides() {
        when(repository.existsByCode(anyString())).thenReturn(true, true, false);
        saveReturnsArgument();
        service.create(null, new CreateLinkRequest("https://example.com", null, null, null), "localhost");
        verify(repository, times(3)).existsByCode(anyString());
    }

    @Test
    void createsOwnedLinkWithAliasAndTitle() {
        when(repository.existsByCode("spring-sale")).thenReturn(false);
        saveReturnsArgument();
        ShortLink link = service.create(7L, new CreateLinkRequest("https://shop.example.com", "spring-sale", "  Spring sale ", NOW.plusSeconds(3600)), "localhost");
        assertEquals("spring-sale", link.getCode());
        assertTrue(link.isCustomAlias());
        assertEquals("Spring sale", link.getTitle());
        assertEquals(7L, link.getOwnerId());
    }

    @Test
    void rejectsInvalidUrl() {
        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(null, new CreateLinkRequest("example.com", null, null, null), "localhost"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void rejectsPastExpiration() {
        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(null, new CreateLinkRequest("https://example.com", null, null, NOW.minusSeconds(60)), "localhost"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void anonymousUsersCannotChooseAlias() {
        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(null, new CreateLinkRequest("https://example.com", "mine", null, null), "localhost"));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void rejectsMalformedAndReservedAliases() {
        for (String alias : new String[]{"ab", "has space", "emoji✨", "dashboard", "API"}) {
            ApiException ex = assertThrows(ApiException.class,
                    () -> service.create(1L, new CreateLinkRequest("https://example.com", alias, null, null), "localhost"), alias);
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus(), alias);
        }
    }

    @Test
    void rejectsTakenAlias() {
        when(repository.existsByCode("taken")).thenReturn(true);
        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(1L, new CreateLinkRequest("https://example.com", "taken", null, null), "localhost"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void updatingSomeoneElsesLinkIsNotFound() {
        when(repository.findByIdAndOwnerId(5L, 2L)).thenReturn(Optional.empty());
        ApiException ex = assertThrows(ApiException.class,
                () -> service.update(2L, 5L, new UpdateLinkRequest("https://example.com", null, null, null, true), "localhost"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void updateChangesFieldsAndEvictsOldAndNewCodes() {
        ShortLink existing = new ShortLink("oldcode", "https://old.example.com", null, 1L, false, null, NOW.minusSeconds(60));
        when(repository.findByIdAndOwnerId(9L, 1L)).thenReturn(Optional.of(existing));
        when(repository.existsByCode("new-alias")).thenReturn(false);
        saveReturnsArgument();

        ShortLink updated = service.update(1L, 9L,
                new UpdateLinkRequest("https://new.example.com", "new-alias", "Title", NOW.plusSeconds(60), false), "localhost");

        assertEquals("https://new.example.com", updated.getOriginalUrl());
        assertEquals("new-alias", updated.getCode());
        assertFalse(updated.isActive());
        assertEquals(LinkStatus.DISABLED, updated.statusAt(NOW));
        verify(cache).evict("oldcode");
        verify(cache).evict("new-alias");
    }

    @Test
    void keepingAnAlreadyPastExpirationIsAllowedWhenEditingOtherFields() {
        ShortLink expired = new ShortLink("abc1234", "https://old.example.com", null, 1L, false, NOW.minusSeconds(10), NOW.minusSeconds(100));
        when(repository.findByIdAndOwnerId(3L, 1L)).thenReturn(Optional.of(expired));
        saveReturnsArgument();
        ShortLink updated = service.update(1L, 3L,
                new UpdateLinkRequest("https://old.example.com", null, "Renamed", NOW.minusSeconds(10), true), "localhost");
        assertEquals("Renamed", updated.getTitle());
        assertEquals(LinkStatus.EXPIRED, updated.statusAt(NOW));
    }

    @Test
    void passwordProtectionRequiresAnAccountAndIsStoredHashed() {
        assertThrows(ApiException.class, () -> service.create(null,
                new CreateLinkRequest("https://example.com", null, null, null, "secret-1"), "localhost"));

        when(repository.existsByCode(anyString())).thenReturn(false);
        saveReturnsArgument();
        ShortLink link = service.create(1L, new CreateLinkRequest("https://example.com", null, null, null, "secret-1"), "localhost");
        assertTrue(link.isPasswordProtected());
        assertNotEquals("secret-1", link.getPasswordHash());
        assertTrue(link.getPasswordHash().startsWith("$2"));
    }

    @Test
    void rejectsTooShortLinkPasswords() {
        when(repository.existsByCode(anyString())).thenReturn(false);
        ApiException e = assertThrows(ApiException.class, () -> service.create(1L,
                new CreateLinkRequest("https://example.com", null, null, null, "abc"), "localhost"));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void updateKeepsSetsOrRemovesThePassword() {
        ShortLink link = new ShortLink("abc1234", "https://example.com", null, 1L, false, null, NOW);
        link.protectWith("$2a$04$existing");
        when(repository.findByIdAndOwnerId(3L, 1L)).thenReturn(Optional.of(link));
        saveReturnsArgument();

        service.update(1L, 3L, new UpdateLinkRequest("https://example.com", null, null, null, true, null, null), "localhost");
        assertEquals("$2a$04$existing", link.getPasswordHash(), "omitted password keeps the current one");

        service.update(1L, 3L, new UpdateLinkRequest("https://example.com", null, null, null, true, "new-pass", null), "localhost");
        assertNotEquals("$2a$04$existing", link.getPasswordHash());

        service.update(1L, 3L, new UpdateLinkRequest("https://example.com", null, null, null, true, null, true), "localhost");
        assertFalse(link.isPasswordProtected());
    }

    @Test
    void unlockChecksThePassword() {
        String hash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4).encode("open-sesame");
        when(cache.resolve("locked1")).thenReturn(Optional.of(new ResolvedLink(9L, "locked1", "https://example.com/x", true, null, hash)));
        assertEquals("https://example.com/x", service.unlock("locked1", "open-sesame").url());
        ApiException wrong = assertThrows(ApiException.class, () -> service.unlock("locked1", "guess"));
        assertEquals(HttpStatus.UNAUTHORIZED, wrong.getStatus());

        when(cache.resolve("paused1")).thenReturn(Optional.of(new ResolvedLink(10L, "paused1", "https://example.com", false, null, hash)));
        assertEquals(HttpStatus.GONE, assertThrows(ApiException.class, () -> service.unlock("paused1", "open-sesame")).getStatus());
    }
}
