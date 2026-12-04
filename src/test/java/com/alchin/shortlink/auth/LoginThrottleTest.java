package com.alchin.shortlink.auth;

import com.alchin.shortlink.common.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class LoginThrottleTest {
    @Test
    void locksAnAccountAfterTooManyFailuresAndUnlocksOnSuccess() {
        LoginThrottle throttle = new LoginThrottle();
        for (int i = 0; i < LoginThrottle.MAX_FAILURES - 1; i++) throttle.recordFailure("a@example.com");
        assertDoesNotThrow(() -> throttle.checkAllowed("a@example.com"));

        throttle.recordFailure("a@example.com");
        ApiException locked = assertThrows(ApiException.class, () -> throttle.checkAllowed("a@example.com"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, locked.getStatus());
        assertDoesNotThrow(() -> throttle.checkAllowed("b@example.com"), "other accounts are unaffected");

        throttle.recordSuccess("a@example.com");
        assertDoesNotThrow(() -> throttle.checkAllowed("a@example.com"));
    }
}
