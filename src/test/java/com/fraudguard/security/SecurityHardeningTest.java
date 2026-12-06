package com.fraudguard.security;

import com.fraudguard.dao.impl.AuditLogDAOImpl;
import com.fraudguard.dao.impl.UserDAOImpl;
import com.fraudguard.exception.AuthenticationException;
import com.fraudguard.exception.DatabaseException;
import com.fraudguard.filter.AuthenticationFilter;
import com.fraudguard.model.Role;
import com.fraudguard.model.User;
import com.fraudguard.model.UserStatus;
import com.fraudguard.service.impl.AuthenticationServiceImpl;
import com.fraudguard.servlet.LogoutServlet;
import com.fraudguard.util.AppConfig;
import com.fraudguard.util.CsrfUtil;
import com.fraudguard.util.DatabaseConnection;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Security Hardening, CSRF, Session, and Fail-Closed Database Tests")
public class SecurityHardeningTest {

    @AfterEach
    void cleanupProperties() {
        System.clearProperty("app.env");
        System.clearProperty("db.allowFallback");
        System.clearProperty("fraudguard.demoMode");
        System.clearProperty("security.secureCookies");
        System.clearProperty("fraudguard.demoUrl");
        System.clearProperty("fraudguard.mainUrl");
        System.clearProperty("db.url");
        System.clearProperty("db.user");
        System.clearProperty("db.password");
        DatabaseConnection.clearOverrideConfig();
        DatabaseConnection.resetDemoSandboxForTesting();
    }

    @Test
    @DisplayName("Production environment forbids H2 fallback, demo mode, and insecure cookies")
    void testProductionFailClosedDefaults() {
        System.setProperty("app.env", "production");
        System.setProperty("db.allowFallback", "true");
        System.setProperty("fraudguard.demoMode", "true");
        System.setProperty("security.secureCookies", "false");

        assertTrue(AppConfig.isProduction());
        assertFalse(AppConfig.isDatabaseFallbackAllowed());
        assertFalse(AppConfig.isDemoMode());
        assertTrue(AppConfig.isSecureCookiesEnabled());
    }

    @Test
    @DisplayName("DatabaseConnection fails safely instead of silently switching to H2 when primary DB fails")
    void testDatabaseFailsClosedWhenPrimaryUnavailable() {
        System.setProperty("app.env", "production");
        System.setProperty("db.url", "jdbc:mysql://127.0.0.1:65432/nonexistent_db?connectTimeout=200&socketTimeout=200");
        System.setProperty("db.user", "invalid");
        System.setProperty("db.password", "invalid");

        assertThrows(DatabaseException.class, DatabaseConnection::getConnection);
        assertFalse(DatabaseConnection.isFallbackActive());
        assertTrue(DatabaseConnection.getDemoCredentials().isEmpty());
    }

    @Test
    @DisplayName("Isolated Demo Mode bypasses primary MySQL and provisions ephemeral per-boot credentials")
    void testIsolatedDemoModeNeverConnectsToMainDatabase() throws Exception {
        System.setProperty("app.env", "demo");
        System.setProperty("fraudguard.demoMode", "true");
        // Point primary MySQL URL at an unreachable port to prove Demo Mode never contacts primary DB
        System.setProperty("db.url", "jdbc:mysql://127.0.0.1:65432/prod_main_db?connectTimeout=100");
        System.setProperty("db.user", "prod_user");
        System.setProperty("db.password", "prod_secret");

        assertFalse(AppConfig.isProduction());
        assertTrue(AppConfig.isDemoMode());

        try (Connection conn = DatabaseConnection.getConnection()) {
            assertNotNull(conn);
            assertTrue(conn.getMetaData().getURL().startsWith("jdbc:h2:mem:fraudguard_demo_sandbox"));
        }

        Map<String, String> creds = DatabaseConnection.getDemoCredentials();
        assertFalse(creds.isEmpty());
        assertTrue(creds.containsKey("john_doe"));

        AuthenticationServiceImpl authService = new AuthenticationServiceImpl(new UserDAOImpl(), new AuditLogDAOImpl());
        User demoCustomer = authService.authenticate("john_doe", creds.get("john_doe"), "127.0.0.1");
        assertEquals("john_doe", demoCustomer.getUsername());
        assertEquals(Role.CUSTOMER, demoCustomer.getRole());

        // Switching back to production must return empty demo credentials
        System.setProperty("app.env", "production");
        assertTrue(DatabaseConnection.getDemoCredentials().isEmpty());
    }

    @Test
    @DisplayName("AppConfig validates Demo and Main site redirect URLs against unsafe schemes")
    void testDemoAndMainSiteUrlSanitization() {
        assertEquals("https://demo.fraudguard.rohanrastogi.in", AppConfig.getDemoSiteUrl());
        assertEquals("https://fraudguard.rohanrastogi.in", AppConfig.getMainSiteUrl());

        System.setProperty("fraudguard.demoUrl", "javascript:alert(1)");
        System.setProperty("fraudguard.mainUrl", "data:text/html,xss");
        assertEquals("https://demo.fraudguard.rohanrastogi.in", AppConfig.getDemoSiteUrl());
        assertEquals("https://fraudguard.rohanrastogi.in", AppConfig.getMainSiteUrl());
    }

    @Test
    @DisplayName("Authentication error message never discloses demo account passwords")
    void testAuthenticationDoesNotLeakDemoPasswords() throws Exception {
        String h2Url = "jdbc:h2:mem:fraudguard_sec_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        DatabaseConnection.setOverrideConfig(h2Url, "sa", "", "org.h2.Driver");
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS users (id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, email VARCHAR(100) NOT NULL UNIQUE, full_name VARCHAR(100) NOT NULL, role VARCHAR(20) NOT NULL, status VARCHAR(20) NOT NULL, balance DECIMAL(15,2) NOT NULL DEFAULT 0.00, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE IF NOT EXISTS audit_logs (id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT, username VARCHAR(50), action VARCHAR(100) NOT NULL, entity_type VARCHAR(50) NOT NULL, entity_id BIGINT, details TEXT, ip_address VARCHAR(45), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
        }

        AuthenticationServiceImpl authService = new AuthenticationServiceImpl(new UserDAOImpl(), new AuditLogDAOImpl());
        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> authService.authenticate("nonexistent_user", "wrong", "127.0.0.1"));

        assertEquals("Invalid username or password.", ex.getMessage());
        assertFalse(ex.getMessage().contains("Admin@123"));
        assertFalse(ex.getMessage().contains("test accounts"));
    }

    @Test
    @DisplayName("AuthenticationFilter blocks state-changing POST requests missing valid CSRF tokens")
    void testFilterRejectsMissingAndInvalidCsrf() throws Exception {
        AuthenticationFilter filter = new AuthenticationFilter();
        MockHttpState state = new MockHttpState("POST", "/fraudguard/transaction/new", "/fraudguard");
        User user = new User(1L, "alice", "hash", "alice@test.com", "Alice", Role.CUSTOMER, UserStatus.ACTIVE, BigDecimal.TEN, null, null);
        state.sessionAttributes.put("currentUser", user);
        state.sessionAttributes.put(CsrfUtil.CSRF_SESSION_ATTR, "valid-csrf-token-123");

        AtomicBoolean chainCalled = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> chainCalled.set(true);

        // Missing CSRF token -> 403
        filter.doFilter(state.request, state.response, chain);
        assertFalse(chainCalled.get());
        assertEquals(HttpServletResponse.SC_FORBIDDEN, state.errorStatus.get());

        // Mismatched CSRF token -> 403
        state.errorStatus.set(0);
        state.params.put(CsrfUtil.CSRF_PARAM_NAME, "wrong-token");
        filter.doFilter(state.request, state.response, chain);
        assertFalse(chainCalled.get());
        assertEquals(HttpServletResponse.SC_FORBIDDEN, state.errorStatus.get());

        // Matching CSRF token -> allowed through
        state.errorStatus.set(0);
        state.params.put(CsrfUtil.CSRF_PARAM_NAME, "valid-csrf-token-123");
        filter.doFilter(state.request, state.response, chain);
        assertTrue(chainCalled.get());
        assertEquals("nosniff", state.headers.get("X-Content-Type-Options"));
        assertEquals("DENY", state.headers.get("X-Frame-Options"));
        assertTrue(state.headers.get("Cache-Control").contains("no-store"));
    }

    @Test
    @DisplayName("AuthenticationFilter invalidates expired sessions exceeding absolute timeout")
    void testFilterInvalidatesExpiredAbsoluteSession() throws Exception {
        AuthenticationFilter filter = new AuthenticationFilter();
        MockHttpState state = new MockHttpState("GET", "/fraudguard/dashboard", "/fraudguard");
        User user = new User(1L, "alice", "hash", "alice@test.com", "Alice", Role.CUSTOMER, UserStatus.ACTIVE, BigDecimal.TEN, null, null);
        state.sessionAttributes.put("currentUser", user);
        state.sessionAttributes.put(AuthenticationFilter.SESSION_LOGIN_TIME_ATTR,
                System.currentTimeMillis() - AppConfig.getAbsoluteSessionTimeoutMillis() - 60_000L);

        AtomicBoolean chainCalled = new AtomicBoolean(false);
        filter.doFilter(state.request, state.response, (req, res) -> chainCalled.set(true));

        assertFalse(chainCalled.get());
        assertTrue(state.sessionInvalidated.get());
        assertEquals("/fraudguard/login?error=session_expired", state.redirectLocation.get());
    }

    @Test
    @DisplayName("LogoutServlet rejects GET and clears session and JSESSIONID cookie on valid POST")
    void testLogoutHardening() throws Exception {
        LogoutServlet servlet = new LogoutServlet();

        // GET logout rejected with 405
        MockHttpState getState = new MockHttpState("GET", "/fraudguard/logout", "/fraudguard");
        servlet.service(getState.request, getState.response);
        assertEquals(HttpServletResponse.SC_METHOD_NOT_ALLOWED, getState.errorStatus.get());
        assertEquals("POST", getState.headers.get("Allow"));

        // Valid CSRF POST logout clears session and expires JSESSIONID cookie
        MockHttpState postState = new MockHttpState("POST", "/fraudguard/logout", "/fraudguard");
        postState.sessionAttributes.put(CsrfUtil.CSRF_SESSION_ATTR, "logout-csrf-abc");
        postState.params.put(CsrfUtil.CSRF_PARAM_NAME, "logout-csrf-abc");

        servlet.service(postState.request, postState.response);
        assertTrue(postState.sessionInvalidated.get());
        assertEquals("/fraudguard/login?loggedOut=true", postState.redirectLocation.get());
        assertFalse(postState.cookies.isEmpty());
        Cookie cleared = postState.cookies.get(0);
        assertEquals("JSESSIONID", cleared.getName());
        assertEquals(0, cleared.getMaxAge());
        assertTrue(cleared.isHttpOnly());
        assertTrue(cleared.getSecure());
    }

    private static final class MockHttpState {
        final Map<String, Object> sessionAttributes = new HashMap<>();
        final Map<String, Object> requestAttributes = new HashMap<>();
        final Map<String, String> params = new HashMap<>();
        final Map<String, String> headers = new HashMap<>();
        final List<Cookie> cookies = new ArrayList<>();
        final AtomicBoolean sessionInvalidated = new AtomicBoolean(false);
        final AtomicInteger errorStatus = new AtomicInteger(0);
        final AtomicReference<String> redirectLocation = new AtomicReference<>();

        final HttpSession session;
        final HttpServletRequest request;
        final HttpServletResponse response;

        MockHttpState(String method, String uri, String contextPath) {
            this.session = (HttpSession) Proxy.newProxyInstance(
                    MockHttpState.class.getClassLoader(),
                    new Class[]{HttpSession.class},
                    (proxy, m, args) -> {
                        switch (m.getName()) {
                            case "getAttribute":
                                return sessionAttributes.get(args[0]);
                            case "setAttribute":
                                sessionAttributes.put((String) args[0], args[1]);
                                return null;
                            case "invalidate":
                                sessionInvalidated.set(true);
                                sessionAttributes.clear();
                                return null;
                            case "getServletContext":
                                return (ServletContext) Proxy.newProxyInstance(
                                        MockHttpState.class.getClassLoader(),
                                        new Class[]{ServletContext.class},
                                        (p2, m2, a2) -> null);
                            default:
                                return defaultReturn(m.getReturnType());
                        }
                    }
            );

            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    MockHttpState.class.getClassLoader(),
                    new Class[]{HttpServletRequest.class},
                    (proxy, m, args) -> {
                        switch (m.getName()) {
                            case "getMethod":
                                return method;
                            case "getRequestURI":
                                return uri;
                            case "getContextPath":
                                return contextPath;
                            case "getRemoteAddr":
                                return "127.0.0.1";
                            case "getParameter":
                                return params.get(args[0]);
                            case "getHeader":
                                return null;
                            case "getSession":
                                if (sessionInvalidated.get()) {
                                    return null;
                                }
                                if (args == null || args.length == 0 || Boolean.TRUE.equals(args[0])) {
                                    return session;
                                }
                                return session;
                            case "getAttribute":
                                return requestAttributes.get(args[0]);
                            case "setAttribute":
                                requestAttributes.put((String) args[0], args[1]);
                                return null;
                            default:
                                return defaultReturn(m.getReturnType());
                        }
                    }
            );

            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    MockHttpState.class.getClassLoader(),
                    new Class[]{HttpServletResponse.class},
                    (proxy, m, args) -> {
                        switch (m.getName()) {
                            case "setHeader":
                                headers.put((String) args[0], (String) args[1]);
                                return null;
                            case "sendError":
                                errorStatus.set((Integer) args[0]);
                                return null;
                            case "sendRedirect":
                                redirectLocation.set((String) args[0]);
                                return null;
                            case "addCookie":
                                cookies.add((Cookie) args[0]);
                                return null;
                            default:
                                return defaultReturn(m.getReturnType());
                        }
                    }
            );
        }

        private static Object defaultReturn(Class<?> type) {
            if (type == boolean.class) return false;
            if (type == int.class) return 0;
            if (type == long.class) return 0L;
            return null;
        }
    }
}
