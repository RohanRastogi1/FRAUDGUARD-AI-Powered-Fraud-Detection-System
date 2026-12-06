# FraudGuard — AI-Powered Fraud Detection System

> **🌐 Live Application URL**: [https://fraudguard.rohanrastogi.in](https://fraudguard.rohanrastogi.in) &bull; **🧪 Isolated Demo Sandbox**: [https://demo.fraudguard.rohanrastogi.in](https://demo.fraudguard.rohanrastogi.in)  
> **📦 Official GitHub Repository**: [https://github.com/RohanRastogi1/FRAUDGUARD-AI-Powered-Fraud-Detection-System](https://github.com/RohanRastogi1/FRAUDGUARD-AI-Powered-Fraud-Detection-System)  
> **📘 Complete User Guide**: [docs/USER_GUIDE.md](docs/USER_GUIDE.md) &bull; **💾 Database Architecture**: [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) &bull; **🎓 Viva Summary**: [docs/IMPLEMENTATION_SUMMARY.md](docs/IMPLEMENTATION_SUMMARY.md)

---

[![Production URL](https://img.shields.io/badge/Live%20Application-fraudguard.rohanrastogi.in-ea580c?style=for-the-badge&logo=google-chrome&logoColor=white)](https://fraudguard.rohanrastogi.in)
[![Demo Sandbox](https://img.shields.io/badge/Demo%20Sandbox-demo.fraudguard.rohanrastogi.in-38bdf8?style=for-the-badge&logo=google-chrome&logoColor=black)](https://demo.fraudguard.rohanrastogi.in)
[![GitHub Repo](https://img.shields.io/badge/GitHub-Repository-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/RohanRastogi1/FRAUDGUARD-AI-Powered-Fraud-Detection-System)
[![Java 21](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Jakarta Servlet](https://img.shields.io/badge/Servlet-Jakarta%206.0-C0262D?style=for-the-badge&logo=eclipse-ide&logoColor=white)](https://jakarta.ee/)
[![Apache Tomcat](https://img.shields.io/badge/Tomcat-10.1%2B-F8DC75?style=for-the-badge&logo=apache-tomcat&logoColor=black)](https://tomcat.apache.org/)
[![MySQL 8.0](https://img.shields.io/badge/Database-MySQL%208.0%2B-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![License](https://img.shields.io/badge/License-MIT-success?style=for-the-badge)](LICENSE)

---

## 1. Executive Summary

**FraudGuard** is an enterprise-grade financial fraud intelligence and autonomous risk-decisioning platform engineered from the ground up using **Core Java**, **Jakarta Servlet 6.0**, **JDBC**, **MySQL 8.0**, and **Vanilla CSS**. 

Designed to process digital transactions with sub-10ms latency, FraudGuard executes multi-layered behavioral heuristic rules, preserves strict ACID financial atomicity, and provides complete explainability for compliance auditing, risk analysts, and executive teams.

### Core Value Proposition
- **⚡ Real-Time Anomaly Scoring**: Evaluates incoming transactions against 7 behavioral heuristics in parallel before funds are moved.
- **🛡️ ACID Financial Integrity**: Atomic balance debits and credits with automatic transactional rollback upon anomaly detection.
- **🔐 Multi-Role RBAC**: Tailored experiences for Customers, Fraud Analysts, and System Administrators.
- **💎 Enterprise Financial Interface**: Custom Vanilla CSS design system featuring WCAG high-contrast Light Mode, Obsidian Dark Mode, glowing border accents, and fully responsive mobile drawer navigation.
- **🎓 Viva & Academic Excellence**: Purpose-built to demonstrate Core Java OOP, multithreading (`ExecutorService`), thread-safe collections, JDBC connection pooling, and Servlet lifecycles.

---

## ✨ What's New — Security, Concurrency & Performance Upgrades (v2.0)

1. **PBKDF2-HMAC-SHA256 Password Hashing (`SecurityUtil.java`)**
   - Upgraded from single-round salted SHA-256 to `PBKDF2WithHmacSHA256` (`120,000` iterations, `256`-bit key, `16`-byte `SecureRandom` salt) with constant-time verification (`MessageDigest.isEqual`) and strict salt validation.
2. **Concurrency-Safe Atomic Transfers (`TransactionDAOImpl.java`, `UserDAOImpl.java`, `TransactionServiceImpl.java`)**
   - Hardened `executeAtomicTransfer()` with deterministic-order `SELECT ... FOR UPDATE` row locks, conditional atomic debits (`WHERE id = ? AND balance >= ?`), atomic recipient credits (`balance = balance + ?`), and authoritative DB user reloads—preventing double-spending and balance overwrites under concurrent requests.
3. **Synchronizer-Token CSRF Protection (`CsrfUtil.java`, `AuthenticationFilter.java`, Servlets & JSPs)**
   - Enforced 256-bit per-session `_csrf` tokens rotated on login and validated in constant time on all state-changing `POST` requests (`/login`, `/logout`, `/transaction/new`, `/admin/alert-action`, `/admin/user-action`).
4. **Fail-Closed Production Database Safety (`DatabaseConnection.java`, `AppConfig.java`)**
   - Removed silent MySQL-to-H2 switching in production. Primary database outages now fail safely by throwing `DatabaseException` instead of writing financial records to temporary in-memory storage.
5. **Isolated Switchable Demo Sandbox (`demo.fraudguard.rohanrastogi.in`)**
   - Removed predictable demo passwords from production builds and UI. Added an isolated Demo Mode toggle that routes users to a completely separate sandbox instance (`APP_ENV=demo`, `DEMO_MODE=true`) backed by its own in-memory H2 sandbox with ephemeral per-boot credentials.
6. **Hardened Sessions, Cookies & Logout (`web.xml`, `META-INF/context.xml`, `AppContextListener.java`, `LogoutServlet.java`)**
   - Configured `HttpOnly`, `Secure`, and `SameSite=Lax` cookies, cookie-only session tracking, 30-minute idle and 8-hour absolute session timeouts, `Cache-Control: no-store` headers on authenticated routes, security event logging, and CSRF-protected `POST`-only logout that explicitly expires `JSESSIONID`.
7. **High-Refresh-Rate & Mobile UI Polish (`index.jsp`, `header.jsp`, `footer.jsp`, `style.css`)**
   - Normalized particle canvas physics with delta-time (`dt`) and batched draw calls to run smoothly at native **60Hz / 90Hz / 120Hz / 144Hz / 240Hz** refresh rates; coalesced high-polling pointer/scroll handlers in `requestAnimationFrame`; removed expensive mobile blur bottlenecks; refined mobile hero buttons/icons; and added an interactive **What's New (v2.0)** pop-up modal (`#whatsNewModal`).

---

## 2. System Architecture

```mermaid
graph TD
    Client["Client Web Browser (JSP + Vanilla CSS Design System)"] -->|HTTPS / WSS| Nginx["Nginx Reverse Proxy (SSL: fraudguard.rohanrastogi.in)"]
    Nginx -->|HTTP :8080| Servlets["Jakarta Servlet 6.0 Layer (Tomcat 10.1+)"]
    Servlets -->|RBAC & Session Inspection| Filter["AuthenticationFilter (Thread-Safe)"]
    Filter -->|Validated Request| Services["Service Layer (AuthService, TxService, FraudService)"]
    Services -->|Context & Invariants| Engine["Fraud Detection Engine (Core Java Heuristics)"]
    Engine -->|Parallel Evaluation| Rules["Modular Fraud Rules (Strategy Pattern)"]
    Rules -->|Aggregated Normalized Score| Engine
    Services -->|ACID Atomic Transfer| DAO["DAO Layer (UserDAO, TxDAO, AlertDAO, AuditDAO)"]
    DAO -->|PreparedStatement / Connection Pool| DB[(MySQL 8.0+ InnoDB / ACID Storage)]
```

---

## 3. Fraud Detection Engine Pipeline

```mermaid
flowchart TD
    Start([Incoming Transaction Request]) --> Validate{Invariants Valid?}
    Validate -- No --> Error([Throw InvalidTransactionException])
    Validate -- Yes --> FetchContext[Fetch Sender Profile & 30-Day Behavioral History]
    FetchContext --> Engine[FraudDetectionEngine]

    subgraph Modular Behavioral Rules
        R1[Rule 1: High Amount Anomaly]
        R2[Rule 2: Velocity Burst Spike]
        R3[Rule 3: Geographic Impossible Speed]
        R4[Rule 4: Sanctions & Blacklisted Account]
        R5[Rule 5: Nocturnal Unusual Hours]
        R6[Rule 6: Hardware Device Fingerprint]
        R7[Rule 7: Rapid Balance Drain]
    end

    Engine --> R1 & R2 & R3 & R4 & R5 & R6 & R7
    R1 & R2 & R3 & R4 & R5 & R6 & R7 --> RiskCalc[RiskCalculator: Weight & Aggregate Score 0-100]

    RiskCalc --> Decision{Risk Decision Tier?}
    Decision -- "CRITICAL (>= 85)" --> Reject[Status: REJECTED\nAbort Transfer\nRollback ACID Tx\nCreate Critical Alert]
    Decision -- "HIGH (60 - 84)" --> Flag[Status: FLAGGED\nHold Funds\nQueue for Analyst Review]
    Decision -- "MEDIUM (30 - 59)" --> Monitor[Status: APPROVED\nCommit Transfer\nLog Advisory Flag]
    Decision -- "LOW (0 - 29)" --> Approve[Status: APPROVED\nCommit Transfer\nNormal Clearance]

    Reject & Flag & Monitor & Approve --> Audit[Append Immutable Audit Trail in MySQL]
    Audit --> End([Return Real-Time Verdict Receipt])
```

---

## 4. Behavioral Rule Matrix & Scoring Weights

| Rule Name | Technical Identifier | Default Weight | Trigger Condition | Anomaly Action |
|---|---|---|---|---|
| **High Amount Rule** | `HIGH_AMOUNT` | 45 | Transfer $> ₹1,00,000$ (or $> 3\times$ customer average) | Escalates risk to High |
| **Velocity Spike Rule** | `VELOCITY_BURST` | 35 | $> 3$ transactions initiated within 5 minutes | Flags bot / automated testing |
| **Geographic Anomaly** | `GEOGRAPHIC_ANOMALY` | 50 | Consecutive locations require transit speed $> 800\text{ km/h}$ | Impossible physical travel flag |
| **Sanctions & Blacklist** | `SANCTIONS_BLACKLIST` | 100 | Recipient account listed on international sanctions | Immediate rejection & abort |
| **Unusual Hours Rule** | `UNUSUAL_HOURS` | 20 | Transfer executed between 01:00 AM and 05:00 AM | Nocturnal behavioral variance flag |
| **New Device Anomaly** | `NEW_DEVICE` | 25 | Unrecognized user-agent / device fingerprint hash | Account takeover advisory flag |
| **Rapid Balance Drain** | `RAPID_DRAIN` | 40 | Transfer drains $> 80\%$ of balance in single transfer / 1 hour | Liquidity liquidation flag |

---

## 5. Entity-Relationship (ER) Schema

```mermaid
erDiagram
    USERS ||--o{ TRANSACTIONS : initiates
    USERS ||--o{ FRAUD_ALERTS : targets
    USERS ||--o{ AUDIT_LOGS : triggers
    TRANSACTIONS ||--o| FRAUD_ALERTS : produces

    USERS {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar email UK
        varchar full_name
        enum role "ADMIN, ANALYST, CUSTOMER"
        enum status "ACTIVE, SUSPENDED, LOCKED"
        decimal balance "15, 2"
        timestamp created_at
        timestamp updated_at
    }

    TRANSACTIONS {
        bigint id PK
        varchar transaction_ref UK
        bigint user_id FK
        decimal amount "15, 2"
        varchar currency "INR, USD"
        varchar recipient_account
        varchar recipient_name
        enum type "P2P, BILL_PAY, MERCHANT, WIRE"
        enum status "APPROVED, FLAGGED, REJECTED"
        varchar location
        varchar ip_address
        varchar device_fingerprint
        int risk_score "0 - 100"
        enum risk_level "LOW, MEDIUM, HIGH, CRITICAL"
        text notes
        timestamp created_at
    }

    FRAUD_ALERTS {
        bigint id PK
        bigint transaction_id FK
        varchar transaction_ref
        bigint user_id FK
        decimal amount "15, 2"
        int risk_score "0 - 100"
        enum risk_level "LOW, MEDIUM, HIGH, CRITICAL"
        varchar triggered_rules
        text reason
        enum status "OPEN, UNDER_REVIEW, RESOLVED, FALSE_POSITIVE"
        varchar reviewed_by
        text review_notes
        timestamp created_at
    }

    AUDIT_LOGS {
        bigint id PK
        bigint user_id
        varchar username
        varchar action
        varchar entity_type
        bigint entity_id
        text details
        varchar ip_address
        timestamp created_at
    }
```

---

## 6. Role-Based Access Control (RBAC) & Account Personas

FraudGuard enforces server-side RBAC across Customer, Fraud Analyst, and Administrator portals. Predictable demo credentials are disabled in production; accounts should be provisioned with `PBKDF2WithHmacSHA256` password hashes via `SecurityUtil` (or explicit non-production `DEMO_*_PASSWORD` environment variables during local testing):

| Persona | Role | Typical Handle | Purpose & Capabilities |
|---|---|---|---|
| **Administrator** | `ADMIN` | `admin` | Executive KPI analytics, user status changes, global transaction monitor, immutable audit logs |
| **Fraud Analyst** | `ANALYST` | `analyst` | Alert triage queue, rule inspection, investigative resolution (Approve vs Reject) |
| **Customer Account** | `CUSTOMER` | `john_doe` | Outgoing INR transfers, transaction history, personal security alert visibility |

---

## 7. Quick Start & Local Installation

### 7.1 Prerequisites
- **Java**: OpenJDK 21 LTS (or newer)
- **Build Tool**: Apache Maven 3.9+
- **Application Server**: Apache Tomcat 10.1+ (Jakarta Servlet 6.0 compatible)
- **Database**: MySQL 8.0+

### 7.2 Automated Windows Quickstart
If running on Windows, FraudGuard includes ready-to-run automation scripts:
```cmd
:: Start main Tomcat server on port 8080 (fail-closed production defaults)
start.bat

:: Stop main Tomcat server (port 8080)
stop.bat

:: Restart main Tomcat server and reload webapp
restart.bat

:: Start isolated Demo Sandbox on port 8081 (in-memory H2, never touches MySQL)
start-demo.bat

:: Stop isolated Demo Sandbox (port 8081)
stop-demo.bat
```

### 7.2b Environment Configuration (Production vs. Isolated Demo)
| Variable | Production Default | Isolated Demo Mode | Purpose |
|---|---|---|---|
| `APP_ENV` | `production` | `demo` | Controls fail-closed production invariants |
| `DB_ALLOW_FALLBACK` | `false` | `true` | Permits H2 fallback only outside production |
| `DEMO_MODE` | `false` | `true` | Activates isolated H2 sandbox & ephemeral demo accounts |
| `SECURE_COOKIES` | `true` | `true` (HTTPS) / `false` (local HTTP) | Controls `Secure` flag on `JSESSIONID` (always `true` in production) |
| `DEMO_SITE_URL` | `https://demo.fraudguard.rohanrastogi.in` | — | Target URL for the **Demo Mode** switch button |
| `MAIN_SITE_URL` | — | `https://fraudguard.rohanrastogi.in` | Return URL from the **Demo Sandbox** banner |

### 7.3 Manual Database Setup
1. Launch MySQL CLI:
   ```bash
   mysql -u root -p
   ```
2. Execute schema and seed data scripts:
   ```sql
   SOURCE database/schema.sql;
   SOURCE database/seed.sql;
   ```
3. Configure connection credentials in `src/main/resources/db.properties` (or copy from `db.properties.example`):
   ```properties
   db.driver=com.mysql.cj.jdbc.Driver
   db.url=jdbc:mysql://localhost:3306/fraudguard_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.user=root
   db.password=your_mysql_password
   ```

### 7.4 Maven Build & Packaging
Compile, run all 47 tests across 7 suites, and generate the deployable WAR:
```bash
mvn clean package
```
Generates: `target/fraudguard.war`.

### 7.5 Deploy to Apache Tomcat 10
Copy the generated WAR file into your Tomcat `webapps/` folder:
```bash
cp target/fraudguard.war $CATALINA_HOME/webapps/
```
Start Tomcat and access the application at:
```
http://localhost:8080/fraudguard/
```

---

## 8. Automated Test Suite

FraudGuard includes **47 automated unit and integration tests across 7 suites** executing with zero external dependencies (powered by in-memory H2 in MySQL mode):

```bash
mvn clean test
```

| Test Class | Focus Area | What It Validates |
|---|---|---|
| **`ModelTest`** | Domain Models & OOP | Encapsulation, risk level boundaries, RBAC role methods, invariant checks |
| **`FraudDetectionEngineTest`** | Detection Core | Evaluation of all 7 rules, multithreaded `ExecutorService` safety, scoring accuracy |
| **`SecurityUtilTest`** | Cryptography | `PBKDF2WithHmacSHA256` hashing (120k iterations), CSRF tokens, constant-time compare, XSS sanitization |
| **`JdbcDaoTest`** | Persistence & ACID | CRUD, `SELECT ... FOR UPDATE` row locking, multi-threaded concurrency safety, atomic rollback |
| **`ServiceLayerTest`** | Business Orchestration | Authentication isolation, transaction authorization, rule integration |
| **`FullPipelineIntegrationTest`** | End-to-End | Registration &rarr; Send Funds &rarr; Heuristic Scoring &rarr; Alert Triage |
| **`SecurityHardeningTest`** | Web & Config Hardening | Fail-closed DB behavior, isolated demo sandbox, CSRF filter rejection, session timeout, `POST`-only logout |

---

## 9. Project Directory Layout

```
FRAUDGUARD — AI-Powered Fraud Detection System/
├── database/
│   ├── schema.sql                     # Normalized DDL tables & indexes
│   └── seed.sql                       # Demonstration accounts & Indian INR data
├── docs/
│   ├── USER_GUIDE.md                  # Comprehensive user manual & rule testing
│   ├── DATABASE_DESIGN.md             # Schema architecture & index strategy
│   └── IMPLEMENTATION_SUMMARY.md      # Core Java & Servlet viva technical notes
├── src/
│   ├── main/
│   │   ├── java/com/fraudguard/
│   │   │   ├── dao/                   # JDBC Data Access Objects & Interfaces
│   │   │   ├── exception/             # Custom exception hierarchy
│   │   │   ├── filter/                # Authentication, CSRF, & RBAC Filters
│   │   │   ├── fraud/                 # Engine, Rule Strategy, & Risk Calculator
│   │   │   ├── model/                 # Domain Entities & Enums
│   │   │   ├── service/               # Business Service Layer
│   │   │   ├── servlet/               # Jakarta Servlets (Controllers)
│   │   │   └── util/                  # AppConfig, CsrfUtil, AppContextListener, DB & PBKDF2 Security
│   │   ├── resources/
│   │   │   ├── db.properties.example  # Production database template
│   │   │   └── db.properties          # Local database credentials (gitignored)
│   │   └── webapp/
│   │       ├── css/style.css          # Enterprise Vanilla CSS design system
│   │       ├── META-INF/context.xml   # SameSite=Lax cookie processor configuration
│   │       ├── WEB-INF/web.xml        # Servlet 6.0 deployment & session descriptor
│   │       └── views/                 # JSP views (Dashboard, Alerts, History, etc.)
│   └── test/java/com/fraudguard/
│       ├── dao/                       # JdbcDaoTest (row locking, concurrency & rollback)
│       ├── fraud/                     # FraudDetectionEngineTest (7 parallel rules)
│       ├── integration/               # FullPipelineIntegrationTest (end-to-end flow)
│       ├── model/                     # ModelTest (OOP invariants & RBAC)
│       ├── security/                  # SecurityHardeningTest (CSRF, session & fail-closed DB)
│       ├── service/                   # ServiceLayerTest (auth & transfer orchestration)
│       └── util/                      # SecurityUtilTest (PBKDF2, CSRF & XSS sanitization)
├── Dockerfile                         # Multi-stage Maven + Tomcat 10.1 container build
├── render.yaml                        # Render cloud deployment configuration
├── pom.xml                            # Maven dependencies & build configuration
├── fraudguard.bat                     # Interactive Windows CLI manager
├── start.bat                          # One-click Windows main server script (8080)
├── stop.bat                           # Main Tomcat shutdown script (8080)
├── start-demo.bat                     # Isolated Windows Demo Sandbox script (8081)
├── stop-demo.bat                      # Demo Sandbox shutdown script (8081)
├── restart.bat                        # Fast recompile & redeploy script
└── README.md                          # Executive project documentation
```

---

## 10. Engineering Team — TeamRootOps

Built by **TeamRootOps** &bull; School of Computing Science and Engineering (SCSE), Galgotias University:
- **Rohan Rastogi** — Team Leader (`ADMIN`) &bull; Lead System Architect, Core Java Engine, Anomaly Detection, Database Architecture & Frontend Engineer
- **Anant Kumar**
- **Kumar Arya**
- **Rohan Tevatia**

---

## 11. License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

*Secure. Autonomous. Real-Time. Powered by FraudGuard AI.*
