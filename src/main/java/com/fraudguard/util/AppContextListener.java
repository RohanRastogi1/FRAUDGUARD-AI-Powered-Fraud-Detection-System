package com.fraudguard.util;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.SessionTrackingMode;
import jakarta.servlet.annotation.WebListener;

import java.util.EnumSet;
import java.util.logging.Logger;

/**
 * Application lifecycle listener that enforces explicit session expiration,
 * cookie-only session tracking, and HttpOnly/Secure cookie attributes.
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    private static final Logger LOGGER = Logger.getLogger(AppContextListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext context = sce.getServletContext();

        // Enforce cookie-only session tracking (prevent JSESSIONID URL rewriting)
        context.setSessionTrackingModes(EnumSet.of(SessionTrackingMode.COOKIE));

        int idleMinutes = Math.max(1, AppConfig.getSessionIdleTimeoutSeconds() / 60);
        context.setSessionTimeout(idleMinutes);

        boolean secureCookies = AppConfig.isSecureCookiesEnabled();
        SessionCookieConfig cookieConfig = context.getSessionCookieConfig();
        cookieConfig.setName("JSESSIONID");
        cookieConfig.setHttpOnly(true);
        cookieConfig.setSecure(secureCookies);

        String ctxPath = context.getContextPath();
        cookieConfig.setPath((ctxPath == null || ctxPath.isEmpty()) ? "/" : ctxPath);

        if (AppConfig.isDemoMode()) {
            DatabaseConnection.ensureDemoSandboxInitialized();
        }

        LOGGER.info(String.format(
                "FraudGuard initialized [env=%s, sessionTimeoutMin=%d, httpOnly=true, secureCookies=%s, dbFallback=%s, demoMode=%s]",
                AppConfig.getEnvironment(),
                idleMinutes,
                secureCookies,
                AppConfig.isDatabaseFallbackAllowed(),
                AppConfig.isDemoMode()
        ));
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        LOGGER.info("FraudGuard context shutting down.");
    }
}
