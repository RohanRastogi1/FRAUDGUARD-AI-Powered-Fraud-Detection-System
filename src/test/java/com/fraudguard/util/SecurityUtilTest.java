package com.fraudguard.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SecurityUtil Tests")
public class SecurityUtilTest {

    @Test
    @DisplayName("PBKDF2 password hashing and verification succeed with random salts")
    void testPasswordHashAndVerify() {
        String rawPassword = "Str0ng!Password#2026";
        String hash1 = SecurityUtil.hashPassword(rawPassword);
        String hash2 = SecurityUtil.hashPassword(rawPassword);

        assertNotNull(hash1);
        assertTrue(hash1.startsWith("pbkdf2_sha256$120000$"));
        assertEquals(4, hash1.split("\\$").length);
        assertNotEquals(hash1, hash2);

        assertTrue(SecurityUtil.verifyPassword(rawPassword, hash1));
        assertTrue(SecurityUtil.verifyPassword(rawPassword, hash2));
        assertFalse(SecurityUtil.verifyPassword("WrongPassword", hash1));
    }

    @Test
    @DisplayName("Deterministic PBKDF2 salt works and legacy SHA-256 or invalid salts are rejected")
    void testDeterministicSaltAndRejection() {
        String salt = "fg_test_salt_2026";
        String hashA = SecurityUtil.hashPassword("TestAdm!9#xQ2", salt);
        String hashB = SecurityUtil.hashPassword("TestAnl!8#wP4", salt);
        String hashC = SecurityUtil.hashPassword("TestUsr!7#mK6", salt);

        assertTrue(SecurityUtil.verifyPassword("TestAdm!9#xQ2", hashA));
        assertTrue(SecurityUtil.verifyPassword("TestAnl!8#wP4", hashB));
        assertTrue(SecurityUtil.verifyPassword("TestUsr!7#mK6", hashC));
        assertFalse(SecurityUtil.verifyPassword("TestAdm!9#xQ9", hashA));

        // Legacy salted SHA-256 format must no longer be accepted
        assertFalse(SecurityUtil.verifyPassword("Admin@123", "fg_salt_2026$lML0jFQ4sxiZuEX+1XvhD7v/IcbANyCsPazOFN4sq7Q="));
        assertFalse(SecurityUtil.verifyPassword("anything", null));
        assertFalse(SecurityUtil.verifyPassword(null, hashA));

        assertThrows(IllegalArgumentException.class, () -> SecurityUtil.hashPassword("pass", ""));
        assertThrows(IllegalArgumentException.class, () -> SecurityUtil.hashPassword("pass", "bad$salt"));
        assertThrows(IllegalArgumentException.class, () -> SecurityUtil.hashPassword(null, salt));
    }

    @Test
    @DisplayName("CSRF token generation and constant-time equality work reliably")
    void testCsrfTokenAndConstantTimeEquals() {
        String t1 = SecurityUtil.generateCsrfToken();
        String t2 = SecurityUtil.generateCsrfToken();
        assertNotNull(t1);
        assertTrue(t1.length() >= 32);
        assertNotEquals(t1, t2);
        assertTrue(SecurityUtil.constantTimeEquals(t1, new String(t1)));
        assertFalse(SecurityUtil.constantTimeEquals(t1, t2));
        assertFalse(SecurityUtil.constantTimeEquals(null, t1));
    }

    @Test
    @DisplayName("HTML sanitization strips dangerous characters")
    void testSanitization() {
        String input = "<script>alert('xss')</script>";
        String sanitized = SecurityUtil.sanitize(input);
        assertFalse(sanitized.contains("<"));
        assertFalse(sanitized.contains(">"));
    }
}
