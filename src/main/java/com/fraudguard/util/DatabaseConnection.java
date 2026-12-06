package com.fraudguard.util;

import com.fraudguard.exception.DatabaseException;

import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages JDBC database connectivity for the FraudGuard platform.
 * Supports configurable connection properties from classpath, environment variables,
 * JVM system properties, and explicit overrides for automated testing.
 *
 * Isolation & Production Safety:
 * - In production (default), fails safely with DatabaseException when primary MySQL is unreachable.
 * - In explicit non-production Demo Mode (APP_ENV=demo + DEMO_MODE=true), bypasses primary MySQL
 *   completely and runs inside an isolated in-memory H2 sandbox database so demo traffic never touches
 *   main application data.
 */
public class DatabaseConnection {

    private static final Logger LOGGER = Logger.getLogger(DatabaseConnection.class.getName());
    private static final String DEFAULT_PROPERTIES_FILE = "db.properties";
    private static Properties cachedProperties = null;

    // Overrides for testing
    private static volatile String overrideUrl = null;
    private static volatile String overrideUser = null;
    private static volatile String overridePassword = null;
    private static volatile String overrideDriver = null;

    // Isolated non-production fallback/demo state
    private static volatile boolean fallbackActive = false;
    private static volatile boolean fallbackInitialized = false;
    private static volatile boolean liveTelemetryEnsured = false;
    private static final String FALLBACK_H2_URL = "jdbc:h2:mem:fraudguard_demo_sandbox;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    private static final Map<String, String> DEMO_RUNTIME_CREDENTIALS = new LinkedHashMap<>();

    static {
        loadProperties();
    }

    private DatabaseConnection() {
        // Prevent instantiation
    }

    private static synchronized void loadProperties() {
        if (cachedProperties != null) return;

        cachedProperties = new Properties();
        try (InputStream in = DatabaseConnection.class.getClassLoader().getResourceAsStream(DEFAULT_PROPERTIES_FILE)) {
            if (in != null) {
                cachedProperties.load(in);
            }
        } catch (Exception ignored) {
        }
    }

    public static void setOverrideConfig(String url, String user, String password, String driver) {
        overrideUrl = url;
        overrideUser = user;
        overridePassword = password;
        overrideDriver = driver;
        if (driver != null) {
            try {
                Class.forName(driver);
            } catch (ClassNotFoundException e) {
                throw new DatabaseException("Failed to load override JDBC driver: " + driver, e);
            }
        }
    }

    public static void clearOverrideConfig() {
        overrideUrl = null;
        overrideUser = null;
        overridePassword = null;
        overrideDriver = null;
    }

    public static synchronized void resetDemoSandboxForTesting() {
        fallbackActive = false;
        fallbackInitialized = false;
        liveTelemetryEnsured = false;
        DEMO_RUNTIME_CREDENTIALS.clear();
    }

    public static String getUrl() {
        if (overrideUrl != null) return overrideUrl;
        String env = System.getenv("DB_URL");
        if (env != null && !env.isEmpty()) return env;
        String sys = System.getProperty("db.url");
        if (sys != null && !sys.isEmpty()) return sys;
        return cachedProperties.getProperty("db.url", "jdbc:mysql://localhost:3306/fraudguard_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=2500&socketTimeout=2500");
    }

    public static String getUser() {
        if (overrideUser != null) return overrideUser;
        String env = System.getenv("DB_USER");
        if (env != null && !env.isEmpty()) return env;
        String sys = System.getProperty("db.user");
        if (sys != null && !sys.isEmpty()) return sys;
        return cachedProperties.getProperty("db.user", "root");
    }

    public static String getPassword() {
        if (overridePassword != null) return overridePassword;
        String env = System.getenv("DB_PASSWORD");
        if (env != null) return env;
        String sys = System.getProperty("db.password");
        if (sys != null) return sys;
        return cachedProperties.getProperty("db.password", "root");
    }

    public static String getDriver() {
        if (overrideDriver != null) return overrideDriver;
        String sys = System.getProperty("db.driver");
        if (sys != null && !sys.isEmpty()) return sys;
        return cachedProperties.getProperty("db.driver", "com.mysql.cj.jdbc.Driver");
    }

    public static boolean isFallbackActive() {
        return fallbackActive;
    }

    /**
     * Returns demo account credentials only when explicit non-production Demo Mode is active.
     * Always returns an empty map in production.
     */
    public static synchronized Map<String, String> getDemoCredentials() {
        if (!AppConfig.isDemoMode()) {
            return Collections.emptyMap();
        }
        ensureDemoSandboxInitialized();
        return Collections.unmodifiableMap(new LinkedHashMap<>(DEMO_RUNTIME_CREDENTIALS));
    }

    /**
     * Eagerly initializes the isolated H2 demo sandbox when Demo Mode is explicitly enabled.
     */
    public static synchronized void ensureDemoSandboxInitialized() {
        if (!AppConfig.isDemoMode() || overrideUrl != null) {
            return;
        }
        try (Connection ignored = getDemoSandboxConnection()) {
            // Initialization and telemetry seeding completed
        } catch (SQLException e) {
            throw new DatabaseException("Failed to initialize isolated demo sandbox: " + e.getMessage(), e);
        }
    }

    /**
     * Obtains a physical JDBC Connection.
     * - When overrideUrl is configured (tests), connects directly to it.
     * - When explicit Demo Mode is active (non-production), routes directly to the isolated H2 sandbox
     *   without ever contacting the primary MySQL database.
     * - Otherwise connects to primary MySQL and fails safely if unavailable (unless non-production
     *   DB_ALLOW_FALLBACK=true is explicitly set).
     */
    public static Connection getConnection() {
        if (overrideUrl != null) {
            try {
                return DriverManager.getConnection(
                        overrideUrl,
                        overrideUser != null ? overrideUser : "sa",
                        overridePassword != null ? overridePassword : ""
                );
            } catch (SQLException e) {
                throw new DatabaseException("Override database connection failed: " + e.getMessage(), e);
            }
        }

        // Complete isolation: Demo Mode never touches the main application's MySQL database
        if (AppConfig.isDemoMode()) {
            return getDemoSandboxConnection();
        }

        // Reuse explicit non-production fallback only if still permitted
        if (fallbackActive) {
            if (!AppConfig.isDatabaseFallbackAllowed()) {
                fallbackActive = false;
                throw new DatabaseException("Database fallback is disabled in the current environment.");
            }
            try {
                return DriverManager.getConnection(FALLBACK_H2_URL, "sa", "");
            } catch (SQLException e) {
                throw new DatabaseException("Embedded fallback database connection error: " + e.getMessage(), e);
            }
        }

        // Try primary MySQL connection
        try {
            Class.forName(getDriver());
            return DriverManager.getConnection(getUrl(), getUser(), getPassword());
        } catch (Exception ex) {
            if (!AppConfig.isDatabaseFallbackAllowed()) {
                LOGGER.log(Level.SEVERE, "Primary database connection failed and embedded fallback is disabled (env={0}).", AppConfig.getEnvironment());
                throw new DatabaseException("Primary database unavailable and H2 fallback is disabled in production.", ex);
            }

            LOGGER.log(Level.WARNING, "Primary MySQL unavailable in non-production environment; initializing explicit H2 fallback.", ex);
            initFallbackDatabase();
            try {
                return DriverManager.getConnection(FALLBACK_H2_URL, "sa", "");
            } catch (SQLException e) {
                throw new DatabaseException("Failed to establish primary and fallback database connections: " + e.getMessage(), e);
            }
        }
    }

    private static Connection getDemoSandboxConnection() {
        initFallbackDatabase();
        try {
            Connection conn = DriverManager.getConnection(FALLBACK_H2_URL, "sa", "");
            ensureLiveTelemetry(conn);
            return conn;
        } catch (SQLException e) {
            throw new DatabaseException("Isolated demo sandbox connection error: " + e.getMessage(), e);
        }
    }

    private static synchronized void initFallbackDatabase() {
        if (fallbackInitialized) return;
        if (!AppConfig.isDatabaseFallbackAllowed() && !AppConfig.isDemoMode()) {
            throw new DatabaseException("Attempted to initialize H2 fallback while disabled.");
        }

        try {
            Class.forName("org.h2.Driver");
            try (Connection conn = DriverManager.getConnection(FALLBACK_H2_URL, "sa", "");
                 Statement stmt = conn.createStatement()) {

                stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                        "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                        "username VARCHAR(100) NOT NULL UNIQUE, " +
                        "password_hash VARCHAR(255) NOT NULL, " +
                        "email VARCHAR(100) NOT NULL UNIQUE, " +
                        "full_name VARCHAR(100) NOT NULL, " +
                        "role VARCHAR(20) NOT NULL, " +
                        "status VARCHAR(20) NOT NULL, " +
                        "balance DECIMAL(15, 2) NOT NULL DEFAULT 0.00, " +
                        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                        "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

                stmt.execute("CREATE TABLE IF NOT EXISTS transactions (" +
                        "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                        "transaction_ref VARCHAR(64) NOT NULL UNIQUE, " +
                        "user_id BIGINT NOT NULL, " +
                        "amount DECIMAL(15, 2) NOT NULL, " +
                        "currency VARCHAR(3) NOT NULL, " +
                        "recipient_account VARCHAR(64) NOT NULL, " +
                        "recipient_name VARCHAR(100) NOT NULL, " +
                        "type VARCHAR(20) NOT NULL, " +
                        "status VARCHAR(20) NOT NULL, " +
                        "location VARCHAR(100), " +
                        "ip_address VARCHAR(45), " +
                        "device_fingerprint VARCHAR(100), " +
                        "risk_score INT NOT NULL, " +
                        "risk_level VARCHAR(20) NOT NULL, " +
                        "notes TEXT, " +
                        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

                stmt.execute("CREATE TABLE IF NOT EXISTS fraud_alerts (" +
                        "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                        "transaction_id BIGINT NOT NULL, " +
                        "transaction_ref VARCHAR(64) NOT NULL, " +
                        "user_id BIGINT NOT NULL, " +
                        "amount DECIMAL(15, 2) NOT NULL, " +
                        "risk_score INT NOT NULL, " +
                        "risk_level VARCHAR(20) NOT NULL, " +
                        "triggered_rules VARCHAR(500) NOT NULL, " +
                        "reason TEXT NOT NULL, " +
                        "status VARCHAR(20) NOT NULL, " +
                        "reviewed_by VARCHAR(50), " +
                        "review_notes TEXT, " +
                        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                        "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

                stmt.execute("CREATE TABLE IF NOT EXISTS audit_logs (" +
                        "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                        "user_id BIGINT, " +
                        "username VARCHAR(100), " +
                        "action VARCHAR(100) NOT NULL, " +
                        "entity_type VARCHAR(50) NOT NULL, " +
                        "entity_id BIGINT, " +
                        "details TEXT, " +
                        "ip_address VARCHAR(45), " +
                        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

                if (AppConfig.isDemoMode()) {
                    seedNonProductionDemoUsers(conn);
                }
            }
            fallbackInitialized = true;
            fallbackActive = true;
        } catch (Exception ex) {
            throw new DatabaseException("Failed to initialize embedded fallback database: " + ex.getMessage(), ex);
        }
    }

    private static void seedNonProductionDemoUsers(Connection conn) throws SQLException {
        String adminPassword = resolveDemoPassword("DEMO_ADMIN_PASSWORD", "admin");
        String analystPassword = resolveDemoPassword("DEMO_ANALYST_PASSWORD", "analyst");
        String customerPassword = resolveDemoPassword("DEMO_CUSTOMER_PASSWORD", "customer");

        DEMO_RUNTIME_CREDENTIALS.clear();
        DEMO_RUNTIME_CREDENTIALS.put("superadmin", adminPassword);
        DEMO_RUNTIME_CREDENTIALS.put("admin", adminPassword);
        DEMO_RUNTIME_CREDENTIALS.put("analyst", analystPassword);
        DEMO_RUNTIME_CREDENTIALS.put("john_doe", customerPassword);

        try (Statement check = conn.createStatement();
             ResultSet rs = check.executeQuery("SELECT COUNT(*) FROM users")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String adminHash = SecurityUtil.hashPassword(adminPassword);
        String analystHash = SecurityUtil.hashPassword(analystPassword);
        String customerHash = SecurityUtil.hashPassword(customerPassword);

        String insertSql = "INSERT INTO users (id, username, password_hash, email, full_name, role, status, balance) " +
                "VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            addDemoUserRow(ps, 1L, "admin", adminHash, "admin@fraudguard.local", "TeamRootOps Admin", "ADMIN", "0.00");
            addDemoUserRow(ps, 2L, "analyst", analystHash, "analyst@fraudguard.local", "Sarah Connor", "ANALYST", "0.00");
            addDemoUserRow(ps, 3L, "john_doe", customerHash, "john@example.com", "Johnathan Doe", "CUSTOMER", "250000.00");
            addDemoUserRow(ps, 4L, "jane_smith", customerHash, "jane@example.com", "Jane Smith", "CUSTOMER", "185400.00");
            addDemoUserRow(ps, 5L, "superadmin", adminHash, "superadmin@fraudguard.local", "TeamRootOps", "ADMIN", "500000.00");
            addDemoUserRow(ps, 6L, "anant_kumar", customerHash, "anant@fraudguard.local", "Anant Kumar", "CUSTOMER", "325000.00");
            addDemoUserRow(ps, 7L, "kumar_arya", customerHash, "kumar@fraudguard.local", "Kumar Arya", "CUSTOMER", "210000.00");
            addDemoUserRow(ps, 8L, "rohan_tevatia", customerHash, "rohan.tevatia@fraudguard.local", "Rohan Tevatia", "CUSTOMER", "480000.00");
        }
    }

    private static void addDemoUserRow(PreparedStatement ps, long id, String username, String passwordHash,
                                       String email, String fullName, String role, String balance) throws SQLException {
        ps.setLong(1, id);
        ps.setString(2, username);
        ps.setString(3, passwordHash);
        ps.setString(4, email);
        ps.setString(5, fullName);
        ps.setString(6, role);
        ps.setBigDecimal(7, new BigDecimal(balance));
        ps.executeUpdate();
    }

    private static String resolveDemoPassword(String envVarName, String roleLabel) {
        String configured = AppConfig.getSetting(null, envVarName, null, null);
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        // Generate an ephemeral non-predictable password per boot rather than hardcoding defaults
        String generated = "FgDemo!" + SecurityUtil.generateCsrfToken().substring(0, 12);
        LOGGER.info(String.format("[DEMO SANDBOX] Generated ephemeral %s password (set %s to customize).", roleLabel, envVarName));
        return generated;
    }

    /**
     * Seeds demo telemetry transactions/alerts only when explicit non-production DEMO_MODE is active.
     */
    public static synchronized void ensureLiveTelemetry(Connection conn) {
        if (conn == null || liveTelemetryEnsured || !AppConfig.isDemoMode()) return;
        try (Statement checkStmt = conn.createStatement()) {
            boolean needSeed = false;
            try (ResultSet rs = checkStmt.executeQuery("SELECT COUNT(*) FROM transactions")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    needSeed = true;
                }
            } catch (SQLException ignore) {
                return;
            }

            if (needSeed) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("INSERT INTO transactions (id, transaction_ref, user_id, amount, currency, recipient_account, recipient_name, type, status, location, ip_address, device_fingerprint, risk_score, risk_level, notes, created_at) VALUES " +
                            "(1, 'TXN-IN-982101', 3, 1240.00, 'INR', 'swiggy@icici', 'Swiggy Instamart', 'PAYMENT', 'APPROVED', 'Mumbai, Maharashtra', '103.21.124.50', 'web-mobile-in-01', 10, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -6, CURRENT_TIMESTAMP)), " +
                            "(2, 'TXN-IN-982102', 4, 14999.00, 'INR', 'flipkart@hdfc', 'Flipkart India Online', 'PAYMENT', 'APPROVED', 'Bengaluru, Karnataka', '49.37.155.88', 'web-client-in-02', 15, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -18, CURRENT_TIMESTAMP)), " +
                            "(3, 'TXN-IN-982103', 6, 850.00, 'INR', 'zomato@axis', 'Zomato Payments', 'PAYMENT', 'APPROVED', 'New Delhi, Delhi', '157.34.192.12', 'app-android-in-03', 5, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -34, CURRENT_TIMESTAMP)), " +
                            "(4, 'TXN-IN-982104', 7, 3200.00, 'INR', 'tatapower@sbi', 'Tata Power EV Hub', 'PAYMENT', 'APPROVED', 'Pune, Maharashtra', '182.73.20.91', 'app-ios-in-04', 12, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -52, CURRENT_TIMESTAMP)), " +
                            "(5, 'TXN-IN-982105', 8, 24800.00, 'INR', 'mmt@kotak', 'MakeMyTrip Booking', 'PAYMENT', 'APPROVED', 'Gurgaon, Haryana', '106.51.77.14', 'web-client-in-05', 22, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -75, CURRENT_TIMESTAMP)), " +
                            "(6, 'TXN-IN-982106', 3, 2150.00, 'INR', 'apollo@icici', 'Apollo Pharmacy', 'PAYMENT', 'APPROVED', 'Hyderabad, Telangana', '103.21.124.50', 'web-mobile-in-01', 8, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -105, CURRENT_TIMESTAMP)), " +
                            "(7, 'TXN-IN-982107', 4, 240000.00, 'INR', 'cryptovault@mule', 'CryptoVault Overseas INR', 'TRANSFER', 'FLAGGED', 'Unknown / Tor Proxy', '185.220.101.5', 'tor-exit-node-99', 78, 'HIGH', 'Flagged for analyst compliance review: HIGH_AMOUNT, VELOCITY_SURGE | Risk Score: 78', TIMESTAMPADD(MINUTE, -135, CURRENT_TIMESTAMP)), " +
                            "(8, 'TXN-IN-982108', 6, 5490.00, 'INR', 'amazonpay@icici', 'Amazon Pay India', 'PAYMENT', 'APPROVED', 'Chennai, Tamil Nadu', '157.34.192.12', 'app-android-in-03', 14, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -160, CURRENT_TIMESTAMP)), " +
                            "(9, 'TXN-IN-982109', 7, 42500.00, 'INR', 'hdfcbank@hdfc', 'HDFC Credit Card Bill', 'TRANSFER', 'APPROVED', 'Mumbai, Maharashtra', '182.73.20.91', 'app-ios-in-04', 18, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -190, CURRENT_TIMESTAMP)), " +
                            "(10, 'TXN-IN-982110', 8, 50000.00, 'INR', 'mule9812@fraud', 'Mule Account Transfer', 'TRANSFER', 'REJECTED', 'Lagos, Nigeria (IP Spoofed)', '197.210.45.12', 'spoofed-mule-proxy-44', 95, 'CRITICAL', 'Auto-rejected by FraudGuard: BLACKLISTED_RECIPIENT, GEO_VELOCITY_ANOMALY | Risk Score: 95', TIMESTAMPADD(MINUTE, -240, CURRENT_TIMESTAMP)), " +
                            "(11, 'TXN-IN-982111', 3, 68500.00, 'INR', 'reliancedigital@sbi', 'Reliance Digital Retail', 'PAYMENT', 'APPROVED', 'Ahmedabad, Gujarat', '103.21.124.50', 'web-mobile-in-01', 25, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -310, CURRENT_TIMESTAMP)), " +
                            "(12, 'TXN-IN-982112', 6, 4320.00, 'INR', 'irctc@pnb', 'IRCTC Ticket Booking', 'PAYMENT', 'APPROVED', 'Kolkata, West Bengal', '157.34.192.12', 'app-android-in-03', 6, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -380, CURRENT_TIMESTAMP)), " +
                            "(13, 'TXN-IN-982113', 4, 180000.00, 'INR', 'escrow991@rbl', 'Rapid Mule Drain Escrow', 'TRANSFER', 'FLAGGED', 'Jaipur, Rajasthan', '49.37.155.88', 'web-client-in-02', 82, 'HIGH', 'Flagged for analyst compliance review: RAPID_BALANCE_DRAIN | Risk Score: 82', TIMESTAMPADD(MINUTE, -450, CURRENT_TIMESTAMP)), " +
                            "(14, 'TXN-IN-982114', 7, 7650.00, 'INR', 'nykaa@icici', 'Nykaa Retail E-commerce', 'PAYMENT', 'APPROVED', 'Bengaluru, Karnataka', '182.73.20.91', 'app-ios-in-04', 12, 'LOW', 'Approved: Standard risk verification passed.', TIMESTAMPADD(MINUTE, -520, CURRENT_TIMESTAMP))");

                    stmt.execute("INSERT INTO fraud_alerts (id, transaction_id, transaction_ref, user_id, amount, risk_score, risk_level, triggered_rules, reason, status, reviewed_by, review_notes, created_at, updated_at) VALUES " +
                            "(1, 7, 'TXN-IN-982107', 4, 240000.00, 78, 'HIGH', 'HIGH_AMOUNT, VELOCITY_SURGE', 'Single transfer ₹2,40,000.00 exceeded threshold and uncharacteristic velocity surge detected.', 'OPEN', NULL, NULL, TIMESTAMPADD(MINUTE, -135, CURRENT_TIMESTAMP), TIMESTAMPADD(MINUTE, -135, CURRENT_TIMESTAMP)), " +
                            "(2, 10, 'TXN-IN-982110', 8, 50000.00, 95, 'CRITICAL', 'BLACKLISTED_RECIPIENT, GEO_VELOCITY_ANOMALY', 'Recipient account matches national mule registry blacklist; unfeasible geo-hop detected.', 'OPEN', NULL, NULL, TIMESTAMPADD(MINUTE, -240, CURRENT_TIMESTAMP), TIMESTAMPADD(MINUTE, -240, CURRENT_TIMESTAMP)), " +
                            "(3, 13, 'TXN-IN-982113', 4, 180000.00, 82, 'HIGH', 'RAPID_BALANCE_DRAIN', 'Transfer represents >80% drain of available liquid balance within minutes of session start.', 'RESOLVED', 'TeamRootOps Admin', 'Customer verified via secondary out-of-band biometric authentication.', TIMESTAMPADD(MINUTE, -450, CURRENT_TIMESTAMP), TIMESTAMPADD(MINUTE, -420, CURRENT_TIMESTAMP))");

                    stmt.execute("INSERT INTO audit_logs (id, user_id, username, action, entity_type, entity_id, details, ip_address, created_at) VALUES " +
                            "(1, 1, 'admin', 'SYSTEM_INIT', 'SYSTEM', 1, 'FraudGuard AI engine initialized with INR currency and real-time behavioral heuristic rules.', '127.0.0.1', TIMESTAMPADD(MINUTE, -600, CURRENT_TIMESTAMP)), " +
                            "(2, 4, 'jane_smith', 'FLAGGED_TRANSACTION', 'TRANSACTION', 7, 'Transaction TXN-IN-982107 flagged for compliance review (Risk Score: 78, Rules: HIGH_AMOUNT, VELOCITY_SURGE).', '185.220.101.5', TIMESTAMPADD(MINUTE, -135, CURRENT_TIMESTAMP)), " +
                            "(3, 8, 'rohan_tevatia', 'BLOCKED_TRANSACTION', 'TRANSACTION', 10, 'Transaction TXN-IN-982110 auto-rejected by FraudGuard (Risk Score: 95, Rules: BLACKLISTED_RECIPIENT, GEO_VELOCITY_ANOMALY).', '197.210.45.12', TIMESTAMPADD(MINUTE, -240, CURRENT_TIMESTAMP)), " +
                            "(4, 1, 'admin', 'RESOLVED_ALERT', 'FRAUD_ALERT', 3, 'Alert #3 for TXN-IN-982113 resolved by TeamRootOps Admin following customer authentication.', '127.0.0.1', TIMESTAMPADD(MINUTE, -420, CURRENT_TIMESTAMP))");
                } catch (SQLException ignore) {
                }
            }

            liveTelemetryEnsured = true;
        } catch (Exception ignore) {
        }
    }

    public static void closeQuietly(AutoCloseable... resources) {
        if (resources == null) return;
        for (AutoCloseable res : resources) {
            if (res != null) {
                try {
                    res.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}
