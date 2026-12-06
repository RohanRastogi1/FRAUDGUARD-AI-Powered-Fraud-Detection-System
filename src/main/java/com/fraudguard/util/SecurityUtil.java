package com.fraudguard.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.Base64;

/**
 * Security utility class providing PBKDF2 password hashing, CSRF token generation,
 * constant-time comparisons, and HTML XSS sanitization.
 */
public final class SecurityUtil {

    public static final String HASH_SCHEME = "pbkdf2_sha256";
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int DEFAULT_ITERATIONS = 120_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_BYTE_LENGTH = 16;
    private static final int CSRF_TOKEN_BYTE_LENGTH = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private SecurityUtil() {
        // Prevent instantiation of utility class
    }

    /**
     * Generates a random 16-byte cryptographic salt encoded in Base64.
     */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Hashes a plain-text password using PBKDF2WithHmacSHA256 with the supplied salt.
     * Output format: pbkdf2_sha256$iterations$salt$base64Hash
     */
    public static String hashPassword(String plainPassword, String salt) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty.");
        }
        if (salt == null || salt.trim().isEmpty() || salt.contains("$")) {
            throw new IllegalArgumentException("Salt must be non-empty and must not contain '$'.");
        }

        byte[] derived = deriveKey(plainPassword.toCharArray(), salt.getBytes(StandardCharsets.UTF_8), DEFAULT_ITERATIONS);
        String encodedHash = Base64.getEncoder().encodeToString(derived);
        Arrays.fill(derived, (byte) 0);
        return HASH_SCHEME + "$" + DEFAULT_ITERATIONS + "$" + salt + "$" + encodedHash;
    }

    /**
     * Hashes a plain-text password with a newly generated 16-byte random salt.
     */
    public static String hashPassword(String plainPassword) {
        return hashPassword(plainPassword, generateSalt());
    }

    /**
     * Verifies a candidate password against a stored PBKDF2WithHmacSHA256 hash using constant-time comparison.
     */
    public static boolean verifyPassword(String candidatePassword, String storedHash) {
        if (candidatePassword == null || candidatePassword.isEmpty() || storedHash == null || storedHash.isEmpty()) {
            return false;
        }

        String[] parts = storedHash.split("\\$", 4);
        if (parts.length != 4 || !HASH_SCHEME.equals(parts[0])) {
            return false;
        }

        int iterations;
        try {
            iterations = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return false;
        }
        if (iterations < 10_000 || parts[2].isEmpty() || parts[3].isEmpty()) {
            return false;
        }

        byte[] expectedBytes;
        try {
            expectedBytes = Base64.getDecoder().decode(parts[3]);
        } catch (IllegalArgumentException e) {
            return false;
        }

        byte[] actualBytes = deriveKey(
                candidatePassword.toCharArray(),
                parts[2].getBytes(StandardCharsets.UTF_8),
                iterations
        );
        try {
            return MessageDigest.isEqual(actualBytes, expectedBytes);
        } finally {
            Arrays.fill(actualBytes, (byte) 0);
            Arrays.fill(expectedBytes, (byte) 0);
        }
    }

    private static byte[] deriveKey(char[] passwordChars, byte[] saltBytes, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(passwordChars, saltBytes, iterations, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("PBKDF2 password hashing failed: " + e.getMessage(), e);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Generates a cryptographically strong 256-bit CSRF token (URL-safe Base64).
     */
    public static String generateCsrfToken() {
        byte[] bytes = new byte[CSRF_TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Performs a constant-time UTF-8 string comparison to prevent timing side channels.
     */
    public static boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Sanitizes strings to prevent cross-site scripting (XSS) in HTML display.
     */
    public static String sanitize(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#x27;");
    }
}
