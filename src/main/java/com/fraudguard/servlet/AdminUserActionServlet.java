package com.fraudguard.servlet;

import com.fraudguard.model.User;
import com.fraudguard.model.UserStatus;
import com.fraudguard.service.AdminService;
import com.fraudguard.service.impl.AdminServiceImpl;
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
 * Servlet handling administrative modifications to user account status (suspend, block, activate).
 */
@WebServlet("/admin/user-action")
public class AdminUserActionServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(AdminUserActionServlet.class.getName());
    private AdminService adminService;

    @Override
    public void init() {
        this.adminService = new AdminServiceImpl();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF token validation failed.");
            return;
        }

        HttpSession session = request.getSession(false);
        User currentUser = session != null ? (User) session.getAttribute("currentUser") : null;

        String userIdStr = request.getParameter("userId");
        String statusStr = request.getParameter("status");

        if (userIdStr != null && statusStr != null) {
            try {
                if (AppConfig.isDemoMode() && ("SUSPENDED".equalsIgnoreCase(statusStr) || "BLOCKED".equalsIgnoreCase(statusStr))) {
                    response.sendRedirect(request.getContextPath() + "/admin/dashboard?msg=action_disabled_demo");
                    return;
                }
                Long userId = Long.parseLong(userIdStr.trim());
                UserStatus status = UserStatus.fromString(statusStr);
                String adminUsername = currentUser != null ? currentUser.getUsername() : "system_admin";

                adminService.updateUserStatus(userId, status, adminUsername);
            } catch (Exception ex) {
                LOGGER.log(Level.WARNING, "Admin user status action failed for userId=" + userIdStr, ex);
                response.sendRedirect(request.getContextPath() + "/admin/dashboard?msg=action_error");
                return;
            }
        }

        response.sendRedirect(request.getContextPath() + "/admin/dashboard?msg=user_status_updated");
    }
}
