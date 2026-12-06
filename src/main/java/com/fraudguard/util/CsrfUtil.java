package com.fraudguard.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Synchronizer-token CSRF protection utility for Jakarta Servlet operations and JSP forms.
 */
public final class CsrfUtil {

    public static final String CSRF_SESSION_ATTR = "CSRF_TOKEN";
    public static final String CSRF_REQUEST_ATTR = "csrfToken";
    public static final String CSRF_PARAM_NAME = "_csrf";
    public static final String CSRF_HEADER_NAME = "X-CSRF-Token";

    private CsrfUtil() {
    }

    /**
     * Returns the current session CSRF token, generating one if absent.
     */
    public static String getOrCreateToken(HttpSession session) {
        if (session == null) {
            return "";
        }
        Object existing = session.getAttribute(CSRF_SESSION_ATTR);
        if (existing instanceof String && !((String) existing).isEmpty()) {
            return (String) existing;
        }
        return rotateToken(session);
    }

    /**
     * Forces generation of a fresh CSRF token (e.g., immediately after login).
     */
    public static String rotateToken(HttpSession session) {
        if (session == null) {
            return "";
        }
        String token = SecurityUtil.generateCsrfToken();
        session.setAttribute(CSRF_SESSION_ATTR, token);
        return token;
    }

    /**
     * Resolves the active CSRF token for the request without unnecessarily creating anonymous sessions.
     */
    public static String getToken(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        Object attr = request.getAttribute(CSRF_REQUEST_ATTR);
        if (attr instanceof String && !((String) attr).isEmpty()) {
            return (String) attr;
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            String token = getOrCreateToken(session);
            request.setAttribute(CSRF_REQUEST_ATTR, token);
            return token;
        }
        return "";
    }

    /**
     * Validates the submitted CSRF parameter or header against the session token in constant time.
     */
    public static boolean isValid(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object sessionTokenObj = session.getAttribute(CSRF_SESSION_ATTR);
        if (!(sessionTokenObj instanceof String) || ((String) sessionTokenObj).isEmpty()) {
            return false;
        }
        String expected = (String) sessionTokenObj;

        String provided = request.getParameter(CSRF_PARAM_NAME);
        if (provided == null || provided.isEmpty()) {
            provided = request.getHeader(CSRF_HEADER_NAME);
        }
        if (provided == null || provided.isEmpty()) {
            return false;
        }

        return SecurityUtil.constantTimeEquals(expected, provided);
    }

    /**
     * Renders an HTML-escaped hidden CSRF form input for JSPs.
     */
    public static String hiddenInput(HttpServletRequest request) {
        String token = getToken(request);
        return "<input type=\"hidden\" name=\"" + CSRF_PARAM_NAME + "\" value=\"" + SecurityUtil.sanitize(token) + "\">";
    }
}
