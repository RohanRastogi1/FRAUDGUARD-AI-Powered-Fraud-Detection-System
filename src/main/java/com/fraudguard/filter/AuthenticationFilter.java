package com.fraudguard.filter;

import com.fraudguard.model.User;
import com.fraudguard.util.AppConfig;
import com.fraudguard.util.CsrfUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Security filter enforcing authentication, RBAC authorization, CSRF validation,
 * session expiration, cache-control headers, and security logging.
 */
@WebFilter("/*")
public class AuthenticationFilter implements Filter {

    public static final String SESSION_LOGIN_TIME_ATTR = "sessionLoginTime";
    private static final Logger LOGGER = Logger.getLogger(AuthenticationFilter.class.getName());

    private final Set<String> publicPrefixes = new HashSet<>(Arrays.asList(
            "/css",
            "/js",
            "/images",
            "/hello",
            "/login",
            "/logout",
            "/docs",
            "/architecture"
    ));

    @Override
    public void init(FilterConfig filterConfig) {
        // Configuration handled dynamically via AppConfig and AppContextListener
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        // Apply baseline HTTP security headers
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        String path = uri.substring(contextPath.length());

        boolean isStaticAsset = path.startsWith("/css") || path.startsWith("/js") || path.startsWith("/images");
        if (!isStaticAsset) {
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, private");
            response.setHeader("Pragma", "no-cache");
            response.setDateHeader("Expires", 0);
        }

        HttpSession session = request.getSession(false);

        // Enforce absolute session lifetime if authenticated
        if (session != null) {
            Object loginTimeObj = session.getAttribute(SESSION_LOGIN_TIME_ATTR);
            if (loginTimeObj instanceof Long) {
                long elapsed = System.currentTimeMillis() - (Long) loginTimeObj;
                if (elapsed > AppConfig.getAbsoluteSessionTimeoutMillis()) {
                    User expiredUser = (User) session.getAttribute("currentUser");
                    LOGGER.warning("Session exceeded absolute timeout for user=" + (expiredUser != null ? expiredUser.getUsername() : "unknown"));
                    session.invalidate();
                    if (!isPublicPath(path) && !path.isEmpty() && !path.equals("/")) {
                        response.sendRedirect(contextPath + "/login?error=session_expired");
                        return;
                    }
                    session = null;
                }
            }
        }

        // Enforce synchronizer-token CSRF verification on all state-changing HTTP methods
        if (!isSafeMethod(request.getMethod())) {
            if (!CsrfUtil.isValid(request)) {
                LOGGER.warning(String.format("Blocked request with invalid/missing CSRF token: method=%s path=%s ip=%s",
                        request.getMethod(), path, request.getRemoteAddr()));
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF token validation failed.");
                return;
            }
        }

        // Ensure active sessions expose CSRF token to JSP views
        if (session != null) {
            request.setAttribute(CsrfUtil.CSRF_REQUEST_ATTR, CsrfUtil.getOrCreateToken(session));
        }

        // Permit root or public asset paths
        if (path.isEmpty() || path.equals("/") || isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        User currentUser = session != null ? (User) session.getAttribute("currentUser") : null;

        // Check if user is authenticated
        if (currentUser == null) {
            response.sendRedirect(contextPath + "/login?error=auth_required");
            return;
        }

        // Check Admin / Analyst authorization for /admin/* paths
        if (path.startsWith("/admin")) {
            if (!currentUser.isAdmin() && !currentUser.isAnalyst()) {
                LOGGER.warning(String.format("Unauthorized /admin access attempt by user=%s path=%s", currentUser.getUsername(), path));
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access Denied: Administrative or Analyst role required.");
                return;
            }

            // Stricter check for user administration operations (Admin only)
            if (path.startsWith("/admin/user-action") && !currentUser.isAdmin()) {
                LOGGER.warning(String.format("Unauthorized /admin/user-action attempt by user=%s", currentUser.getUsername()));
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access Denied: System Administrator role required for account management.");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private boolean isSafeMethod(String method) {
        return "GET".equalsIgnoreCase(method)
                || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method);
    }

    private boolean isPublicPath(String path) {
        if (path.equals("/login") || path.equals("/logout") || path.equals("/hello")) {
            return true;
        }
        for (String prefix : publicPrefixes) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void destroy() {
        // Cleanup if needed
    }
}
