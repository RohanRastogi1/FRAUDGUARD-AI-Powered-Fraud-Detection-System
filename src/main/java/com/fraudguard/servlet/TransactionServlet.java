package com.fraudguard.servlet;

import com.fraudguard.exception.InvalidTransactionException;
import com.fraudguard.model.Transaction;
import com.fraudguard.model.TransactionType;
import com.fraudguard.model.User;
import com.fraudguard.service.TransactionService;
import com.fraudguard.service.impl.TransactionServiceImpl;
import com.fraudguard.util.CsrfUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet handling submission and real-time fraud scoring of new financial transactions.
 */
@WebServlet("/transaction/new")
public class TransactionServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(TransactionServlet.class.getName());
    private TransactionService transactionService;

    @Override
    public void init() {
        this.transactionService = new TransactionServiceImpl();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/views/transaction_submit.jsp").forward(request, response);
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
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=auth_required");
            return;
        }

        String amountStr = request.getParameter("amount");
        String recipientAccount = request.getParameter("recipientAccount");
        String recipientName = request.getParameter("recipientName");
        String typeStr = request.getParameter("type");
        String location = request.getParameter("location");
        String deviceFingerprint = request.getParameter("deviceFingerprint");

        // Derive client IP safely
        String clientIp = request.getHeader("X-Forwarded-For");
        if (clientIp == null || clientIp.trim().isEmpty() || "unknown".equalsIgnoreCase(clientIp.trim())) {
            clientIp = request.getRemoteAddr();
        } else {
            int comma = clientIp.indexOf(',');
            clientIp = (comma > 0 ? clientIp.substring(0, comma) : clientIp).trim();
        }

        try {
            if (amountStr == null || amountStr.trim().isEmpty()) {
                throw new InvalidTransactionException("Transaction amount is required.");
            }

            BigDecimal amount;
            try {
                amount = new BigDecimal(amountStr.trim());
            } catch (NumberFormatException nfe) {
                throw new InvalidTransactionException("Invalid amount format. Please enter a valid numerical value.");
            }

            TransactionType type = TransactionType.fromString(typeStr);
            if (location == null || location.trim().isEmpty()) {
                location = "Online / Mobile App";
            }
            if (deviceFingerprint == null || deviceFingerprint.trim().isEmpty()) {
                String ua = request.getHeader("User-Agent");
                deviceFingerprint = "web-client-" + (ua != null ? ua.hashCode() : 0);
            }

            Transaction tx = new Transaction(
                    currentUser.getId(),
                    amount,
                    recipientAccount != null ? recipientAccount.trim() : "",
                    recipientName != null ? recipientName.trim() : "",
                    type,
                    location.trim(),
                    clientIp,
                    deviceFingerprint.trim()
            );

            // Execute transaction pipeline
            TransactionService.TransactionProcessResult result = transactionService.processTransaction(tx, currentUser);
            session.setAttribute("currentUser", currentUser);

            request.setAttribute("result", result);
            request.setAttribute("transaction", result.getTransaction());
            request.setAttribute("riskScore", result.getRiskScore());
            request.setAttribute("alert", result.getFraudAlert());

            request.getRequestDispatcher("/views/transaction_result.jsp").forward(request, response);

        } catch (InvalidTransactionException ite) {
            request.setAttribute("errorMessage", ite.getMessage());
            request.setAttribute("amount", amountStr);
            request.setAttribute("recipientAccount", recipientAccount);
            request.setAttribute("recipientName", recipientName);
            request.setAttribute("type", typeStr);
            request.setAttribute("location", location);
            request.getRequestDispatcher("/views/transaction_submit.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Transaction processing failed", e);
            request.setAttribute("errorMessage", "Transaction could not be completed. Please try again.");
            request.getRequestDispatcher("/views/transaction_submit.jsp").forward(request, response);
        }
    }
}
