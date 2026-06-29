package com.firesentry.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoginRateLimiterTest {

    private final LoginRateLimiter limiter = LoginRateLimiter.getInstance();

    @AfterEach
    void cleanup() {
        limiter.reset("testuser");
    }

    @Test
    void testNotBlockedInitially() {
        assertFalse(limiter.isBlocked("testuser"));
    }

    @Test
    void testBlockedAfterMaxAttempts() {
        for (int i = 0; i < 5; i++) {
            limiter.recordFailed("testuser");
        }
        assertTrue(limiter.isBlocked("testuser"));
    }

    @Test
    void testResetClearsBlock() {
        for (int i = 0; i < 5; i++) {
            limiter.recordFailed("testuser");
        }
        assertTrue(limiter.isBlocked("testuser"));
        limiter.reset("testuser");
        assertFalse(limiter.isBlocked("testuser"));
    }

    @Test
    void testNotBlockedBeforeMax() {
        for (int i = 0; i < 3; i++) {
            limiter.recordFailed("testuser");
        }
        assertFalse(limiter.isBlocked("testuser"));
    }

    @Test
    void testBlockRemainingSeconds() {
        for (int i = 0; i < 5; i++) {
            limiter.recordFailed("testuser");
        }
        assertTrue(limiter.getBlockRemainingSeconds("testuser") > 0);
    }

    @Test
    void testBlockRemainingZeroWhenNotBlocked() {
        assertEquals(0, limiter.getBlockRemainingSeconds("unknown"));
    }
}
