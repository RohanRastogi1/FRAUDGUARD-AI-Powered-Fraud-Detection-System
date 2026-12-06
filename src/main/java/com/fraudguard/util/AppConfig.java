package com.fraudguard.util;

import java.io.InputStream;
import java.util.Properties;

/**
 * Centralized application configuration with fail-safe production defaults.
 * Priority order: JVM system property -> environment variable -> db.properties -> secure default.
 */
public final class AppConfig {

    private static final String PROPERTIES_FILE = "db.properties";
    private static final long DEFAULT_ABSOLUTE_SESSION_TIMEOUT_MS = 8L * 60L * 60L * 1000L; // 8 hours
    private static final int DEFAULT_IDLE_TIMEOUT_SECONDS = 30 * 60; // 30 minutes
    private static volatile Properties cachedProperties;

    private AppConfig() {
    }

    private static Properties getProperties() {
        Properties props = cachedProperties;
        if (props != null) {
            return props;
        }
        synchronized (AppConfig.class) {
            if (cachedProperties == null) {
                Properties loaded = new Properties();
                try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
                    if (in != null) {
                        loaded.load(in);
                    }
                } catch (Exception ignored) {
                }
                cachedProperties = loaded;
            }
            return cachedProperties;
        }
    }

    public static String getSetting(String sysProp, String envVar, String fileProp, String defaultValue) {
        if (sysProp != null) {
            String sys = System.getProperty(sysProp);
            if (sys != null && !sys.trim().isEmpty()) {
                return sys.trim();
            }
        }
        if (envVar != null) {
            String env = System.getenv(envVar);
            if (env != null && !env.trim().isEmpty()) {
                return env.trim();
            }
        }
        if (fileProp != null) {
            String fileVal = getProperties().getProperty(fileProp);
            if (fileVal != null && !fileVal.trim().isEmpty()) {
                return fileVal.trim();
            }
        }
        return defaultValue;
    }

    public static String getEnvironment() {
        String env = getSetting("app.env", "APP_ENV", "app.env", null);
        if (env == null) {
            env = getSetting("fraudguard.env", "FRAUDGUARD_ENV", null, "production");
        }
        return env.toLowerCase();
    }

    public static boolean isProduction() {
        String env = getEnvironment();
        return "production".equals(env) || "prod".equals(env);
    }

    /**
     * H2 fallback is strictly prohibited in production and defaults to false everywhere.
     */
    public static boolean isDatabaseFallbackAllowed() {
        if (isProduction()) {
            return false;
        }
        String raw = getSetting("db.allowFallback", "DB_ALLOW_FALLBACK", "db.allowFallback", "false");
        return Boolean.parseBoolean(raw);
    }

    /**
     * Demo seeding and demo mode behaviors are disabled in production and off by default.
     */
    public static boolean isDemoMode() {
        if (isProduction()) {
            return false;
        }
        String raw = getSetting("fraudguard.demoMode", "DEMO_MODE", "app.demoMode", "false");
        return Boolean.parseBoolean(raw);
    }

    /**
     * Secure cookies default to true in all environments and cannot be disabled in production.
     */
    public static boolean isSecureCookiesEnabled() {
        if (isProduction()) {
            return true;
        }
        String raw = getSetting("security.secureCookies", "SECURE_COOKIES", "security.secureCookies", "true");
        return Boolean.parseBoolean(raw);
    }

    public static int getSessionIdleTimeoutSeconds() {
        String raw = getSetting("security.sessionIdleSeconds", "SESSION_IDLE_SECONDS", "security.sessionIdleSeconds", null);
        if (raw != null) {
            try {
                int parsed = Integer.parseInt(raw);
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return DEFAULT_IDLE_TIMEOUT_SECONDS;
    }

    private static final String DEFAULT_DEMO_SITE_URL = "https://demo.fraudguard.rohanrastogi.in";
    private static final String DEFAULT_MAIN_SITE_URL = "https://fraudguard.rohanrastogi.in";

    public static String getDemoSiteUrl() {
        return sanitizeExternalUrl(
                getSetting("fraudguard.demoUrl", "DEMO_SITE_URL", "app.demoUrl", DEFAULT_DEMO_SITE_URL),
                DEFAULT_DEMO_SITE_URL
        );
    }

    public static String getMainSiteUrl() {
        return sanitizeExternalUrl(
                getSetting("fraudguard.mainUrl", "MAIN_SITE_URL", "app.mainUrl", DEFAULT_MAIN_SITE_URL),
                DEFAULT_MAIN_SITE_URL
        );
    }

    private static String sanitizeExternalUrl(String candidate, String fallback) {
        if (candidate == null) {
            return fallback;
        }
        String trimmed = candidate.trim();
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return trimmed;
        }
        return fallback;
    }

    public static long getAbsoluteSessionTimeoutMillis() {
        String raw = getSetting("security.sessionMaxAgeMillis", "SESSION_MAX_AGE_MILLIS", "security.sessionMaxAgeMillis", null);
        if (raw != null) {
            try {
                long parsed = Long.parseLong(raw);
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return DEFAULT_ABSOLUTE_SESSION_TIMEOUT_MS;
    }
}
