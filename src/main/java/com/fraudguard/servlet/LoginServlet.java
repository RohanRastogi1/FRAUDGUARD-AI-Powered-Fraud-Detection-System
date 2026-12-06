package com.fraudguard.servlet;

import com.fraudguard.exception.AuthenticationException;
import com.fraudguard.filter.AuthenticationFilter;
import com.fraudguard.model.User;
import com.fraudguard.service.AuthenticationService;
import com.fraudguard.service.impl.AuthenticationServiceImpl;
import com.fraudguard.util.AppConfig;
import com.fraudguard.util.CsrfUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet handling user login authentication, session fixation protection,
 * explicit session expiration, and CSRF token rotation.
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(LoginServlet.class.getName());
    private AuthenticationService authService;

    @Override
    public void init() {
        this.authService = new AuthenticationServiceImpl();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("currentUser") != null) {
            User user = (User) session.getAttribute("currentUser");
            if (user.isAdmin() || user.isAnalyst()) {
                response.sendRedirect(request.getContextPath() + "/admin/dashboard");
            } else {
                response.sendRedirect(request.getContextPath() + "/dashboard");
            }
            return;
        }

        // Provision a pre-login session solely for synchronizer-token CSRF protection
        HttpSession preAuthSession = request.getSession(true);
        preAuthSession.setMaxInactiveInterval(AppConfig.getSessionIdleTimeoutSeconds());
        request.setAttribute(CsrfUtil.CSRF_REQUEST_ATTR, CsrfUtil.getOrCreateToken(preAuthSession));

        request.getRequestDispatcher("/views/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Defense-in-depth CSRF verification in addition to AuthenticationFilter
        if (!CsrfUtil.isValid(request)) {
            LOGGER.warning("Rejected login POST with invalid/missing CSRF token from IP=" + request.getRemoteAddr());
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF token validation failed.");
            return;
        }

        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String clientIp = extractClientIp(request);

        try {
            User authenticatedUser = authService.authenticate(username, password, clientIp);

            // Defend against session fixation: invalidate old session and create fresh session
            HttpSession oldSession = request.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }

            HttpSession session = request.getSession(true);
            session.setAttribute("currentUser", authenticatedUser);
            session.setAttribute(AuthenticationFilter.SESSION_LOGIN_TIME_ATTR, System.currentTimeMillis());
            session.setMaxInactiveInterval(AppConfig.getSessionIdleTimeoutSeconds());
            CsrfUtil.rotateToken(session);

            if (authenticatedUser.isAdmin() || authenticatedUser.isAnalyst()) {
                response.sendRedirect(request.getContextPath() + "/admin/dashboard");
            } else {
                response.sendRedirect(request.getContextPath() + "/dashboard");
            }

        } catch (AuthenticationException ae) {
            HttpSession preAuthSession = request.getSession(true);
            request.setAttribute(CsrfUtil.CSRF_REQUEST_ATTR, CsrfUtil.getOrCreateToken(preAuthSession));
            request.setAttribute("errorMessage", ae.getMessage());
            request.setAttribute("enteredUsername", username);
            request.getRequestDispatcher("/views/login.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Authentication failed unexpectedly", e);
            HttpSession preAuthSession = request.getSession(true);
            request.setAttribute(CsrfUtil.CSRF_REQUEST_ATTR, CsrfUtil.getOrCreateToken(preAuthSession));
            request.setAttribute("errorMessage", "Authentication service is temporarily unavailable.");
            request.getRequestDispatcher("/views/login.jsp").forward(request, response);
        }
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
