package com.alchin.shortlink.auth;

import com.alchin.shortlink.config.AppProperties;
import com.alchin.shortlink.support.TestProperties;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class TokenServiceTest {
    private final AppProperties props = TestProperties.defaults();
    private final TokenService tokens = new TokenService(new SigningKeys(props), props, Clock.systemUTC());

    private static User user(long id) {
        User user = new User("ada@example.com", "Ada", "hash", Instant.now());
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    void issuedTokenVerifies() {
        AuthUser principal = tokens.verify(tokens.issue(user(12))).orElseThrow();
        assertEquals(12L, principal.id());
        assertEquals("ada@example.com", principal.email());
    }

    @Test
    void rejectsTamperedToken() {
        String token = tokens.issue(user(12));
        String[] parts = token.split("\\.");
        String forged = parts[0] + "." + parts[1].substring(0, parts[1].length() - 2) + "xx." + parts[2];
        assertTrue(tokens.verify(forged).isEmpty());
        assertTrue(tokens.verify("garbage").isEmpty());
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        AppProperties other = new AppProperties(null,
                new AppProperties.Jwt("another-secret-another-secret-another-secret", Duration.ofDays(7), "sl_session", false),
                props.rateLimit(), props.safety());
        String foreign = new TokenService(new SigningKeys(other), other, Clock.systemUTC()).issue(user(12));
        assertTrue(tokens.verify(foreign).isEmpty());
    }

    @Test
    void rejectsExpiredToken() {
        Clock past = Clock.fixed(Instant.now().minus(Duration.ofDays(30)), ZoneOffset.UTC);
        String old = new TokenService(new SigningKeys(props), props, past).issue(user(12));
        assertTrue(tokens.verify(old).isEmpty());
    }

    @Test
    void shortSecretsAreRejected() {
        AppProperties weak = new AppProperties(null,
                new AppProperties.Jwt("too-short", Duration.ofDays(7), "sl_session", false), props.rateLimit(), props.safety());
        assertThrows(IllegalStateException.class, () -> new SigningKeys(weak));
    }
}
