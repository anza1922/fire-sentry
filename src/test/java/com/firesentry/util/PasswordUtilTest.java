package com.firesentry.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    @Test
    void testHashAndMatches() {
        String password = "admin123";
        String hash = PasswordUtil.hash(password);
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2a$"));
        assertTrue(PasswordUtil.matches(password, hash));
    }

    @Test
    void testWrongPassword() {
        String hash = PasswordUtil.hash("correct");
        assertFalse(PasswordUtil.matches("wrong", hash));
    }

    @Test
    void testNullSafety() {
        assertFalse(PasswordUtil.matches(null, "hash"));
        assertFalse(PasswordUtil.matches("test", null));
        assertFalse(PasswordUtil.matches(null, null));
    }

    @Test
    void testLegacySha256Compatibility() {
        String legacyHash = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
        assertTrue(PasswordUtil.matches("admin123", legacyHash));
    }
}
