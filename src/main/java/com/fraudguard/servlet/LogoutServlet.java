package com.fraudguard.servlet;

import com.fraudguard.model.User;
import com.fraudguard.service.AuthenticationService;
import com.fraudguard.service.impl.AuthenticationServiceImpl;
import com.fraudguard.util.AppConfig;
import com.fraudguard.util.CsrfUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Logger;

/**
 * Servlet handling CSRF-protected user logout, session invalidation,
 * JSESSIONID cookie clearing, and security audit logging.
 */
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(LogoutServlet.class.getName());
    private AuthenticationService authService;

    @Override
    public void init() {
        this.authService = new AuthenticationServiceImpl();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Reject GET-based logout so cross-site GET requests cannot terminate user sessions
        response.setHeader("Allow", "POST");
        response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "Logout requires a POST request with a valid CSRF token.");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CsrfUtil.isValid(request)) {
            LOGGER.warning("Rejected logout POST with invalid/missing CSRF token from IP=" + request.getRemoteAddr());
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF token validation failed.");
            return;
        }

        HttpSession session = request.getSession(false);
        if (session != null) {
            User user = (User) session.getAttribute("currentUser");
            if (user != null) {
                try {
                    authService.logout(user, extractClientIp(request));
                } catch (Exception ex) {
                    LOGGER.warning("Failed to persist logout audit log for user=" + user.getUsername());
                }
            }
            session.invalidate();
        }

        // Explicitly expire JSESSIONID cookie on the client
        String ctxPath = request.getContextPath();
        String cookiePath = (ctxPath == null || ctxPath.isEmpty()) ? "/" : ctxPath;
        boolean secure = AppConfig.isSecureCookiesEnabled();

        Cookie expiredSessionCookie = new Cookie("JSESSIONID", "");
        expiredSessionCookie.setMaxAge(0);
        expiredSessionCookie.setHttpOnly(true);
        expiredSessionCookie.setSecure(secure);
        expiredSessionCookie.setPath(cookiePath);
        response.addCookie(expiredSessionCookie);

        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, private");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        response.sendRedirect(request.getContextPath() + "/login?loggedOut=true");
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty() && !"unknown".equalsIgnoreCase(forwarded)) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
