# CBLOS — Corporate Banking Loan Origination System
## Complete Project Documentation

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Technology Stack](#2-technology-stack)
3. [Project Structure](#3-project-structure)
4. [Maven Dependencies (pom.xml)](#4-maven-dependencies-pomxml)
5. [Configuration (application.properties)](#5-configuration-applicationproperties)
6. [Database Design](#6-database-design)
7. [Backend — Java Packages & Classes](#7-backend--java-packages--classes)
   - 7.1 [Entry Point](#71-entry-point)
   - 7.2 [Config Package](#72-config-package)
   - 7.3 [Model Package](#73-model-package)
   - 7.4 [Repository Package](#74-repository-package)
   - 7.5 [Service Package](#75-service-package)
   - 7.6 [Controller Package](#76-controller-package)
8. [Frontend — Templates & Static Files](#8-frontend--templates--static-files)
   - 8.1 [Thymeleaf Templates](#81-thymeleaf-templates)
   - 8.2 [JavaScript — api.js](#82-javascript--apijs)
   - 8.3 [JavaScript — utils.js](#83-javascript--utilsjs)
   - 8.4 [CSS — cblos.css](#84-css--cbloscss)
9. [REST API Reference](#9-rest-api-reference)
10. [Security & Role-Based Access](#10-security--role-based-access)
11. [Risk Scoring Algorithm](#11-risk-scoring-algorithm)
12. [Loan Amortization (EMI) Algorithm](#12-loan-amortization-emi-algorithm)
13. [Application Flow (End-to-End)](#13-application-flow-end-to-end)
14. [How to Run the Project](#14-how-to-run-the-project)

---

## 1. Project Overview

CBLOS (Corporate Banking Loan Origination System) is a **Spring Boot** web application that manages the complete lifecycle of corporate loan applications — from initial submission through credit evaluation, multi-level approval, document management, and final disbursement.

### Key Capabilities

| Module | What It Does |
|---|---|
| Loan Applications | Submit and track corporate loan requests |
| Credit Evaluation | Auto-scores creditworthiness using a risk algorithm |
| Approval Management | Multi-level (L1 Manager → L2 Director) approval workflow |
| Document Management | Link and validate supporting documents |
| Disbursement | EMI-based loan disbursement with amortisation schedule |
| Reports | Loan status statistics and disbursement overview |

---

## 2. Technology Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java | 21 |
| Framework | Spring Boot | 4.0.2 |
| Web MVC | Spring Web MVC | (via Boot) |
| Security | Spring Security | (via Boot) |
| ORM | Spring Data JPA + Hibernate | (via Boot) |
| Database | MySQL | 8.0 |
| Template Engine | Thymeleaf + Thymeleaf Security Extras | (via Boot) |
| Build Tool | Maven (Maven Wrapper) | — |
| Frontend | Vanilla JS + Fetch API | — |
| Monitoring | Spring Boot Actuator | — |
| API Docs | SpringDoc OpenAPI (Swagger) | 2.3.0 |

---

## 3. Project Structure

```
CBLOS/
├── pom.xml                          ← Maven build & dependency config
├── mvnw / mvnw.cmd                  ← Maven wrapper scripts
├── src/
│   ├── main/
│   │   ├── java/com/banking/cblos/
│   │   │   ├── CblosApplication.java          ← Main entry point
│   │   │   ├── config/
│   │   │   │   ├── SecurityConfig.java        ← Spring Security rules
│   │   │   │   └── CorsConfig.java            ← CORS configuration
│   │   │   ├── model/
│   │   │   │   ├── LoanApplication.java       ← Entity
│   │   │   │   ├── LoanStatus.java            ← Enum: Pending/Approved/Rejected
│   │   │   │   ├── Approval.java              ← Entity
│   │   │   │   ├── ApprovalStatus.java        ← Enum: Pending/Approved/Rejected
│   │   │   │   ├── CreditEvaluation.java      ← Entity
│   │   │   │   ├── Disbursement.java          ← Entity
│   │   │   │   ├── Document.java              ← Entity
│   │   │   │   └── dto/
│   │   │   │       └── DisbursementRequest.java ← DTO (data transfer object)
│   │   │   ├── repository/
│   │   │   │   ├── LoanApplicationRepository.java
│   │   │   │   ├── ApprovalRepository.java
│   │   │   │   ├── CreditEvaluationRepository.java
│   │   │   │   ├── DisbursementRepository.java
│   │   │   │   └── DocumentRepository.java
│   │   │   ├── service/
│   │   │   │   ├── ApprovalService.java
│   │   │   │   ├── CreditEvaluationService.java
│   │   │   │   ├── DisbursementService.java
│   │   │   │   └── DocumentService.java
│   │   │   └── controller/
│   │   │       ├── AuthController.java        ← /login page
│   │   │       ├── DashboardController.java   ← / and /dashboard
│   │   │       ├── PageController.java        ← Module page routes
│   │   │       ├── LoanApplicationController.java
│   │   │       ├── ApprovalController.java
│   │   │       ├── CreditEvaluationController.java
│   │   │       ├── DisbursementController.java
│   │   │       ├── DocumentController.java
│   │   │       └── ReportingController.java
│   │   └── resources/
│   │       ├── application.properties         ← App configuration
│   │       ├── templates/                     ← Thymeleaf HTML pages
│   │       │   ├── login.html
│   │       │   ├── dashboard.html
│   │       │   ├── loans.html
│   │       │   ├── evaluate.html
│   │       │   ├── approve.html
│   │       │   ├── documents.html
│   │       │   ├── disburse.html
│   │       │   └── reports.html
│   │       └── static/
│   │           ├── css/cblos.css              ← Global stylesheet
│   │           └── js/
│   │               ├── api.js                 ← All REST API calls
│   │               └── utils.js               ← UI helper functions
│   └── test/
│       └── java/com/banking/cblos/
│           ├── CblosApplicationTests.java
│           └── service/
│               └── CreditEvaluationServiceTest.java
└── uploads/                                   ← File upload storage directory
```

---

## 4. Maven Dependencies (pom.xml)

| Dependency | Purpose | Scope |
|---|---|---|
| `spring-boot-starter-web` | Enables HTTP server, REST controllers, JSON serialization (Jackson) | compile |
| `spring-boot-starter-webmvc` | Spring MVC support (DispatcherServlet, @Controller, @RequestMapping) | compile |
| `spring-boot-starter-data-jpa` | JPA (Java Persistence API) + Hibernate ORM for database access | compile |
| `spring-boot-starter-security` | Authentication, authorization, session management | compile |
| `spring-boot-starter-thymeleaf` | Server-side HTML template engine | compile |
| `thymeleaf-extras-springsecurity6` | Adds `sec:authorize` tags to Thymeleaf (show/hide by role) | compile |
| `spring-boot-starter-validation` | Bean Validation (e.g., `@NotNull`, `@Size`) | compile |
| `spring-boot-starter-actuator` | Production monitoring endpoints (`/actuator/health`, `/actuator/info`) | compile |
| `mysql-connector-j` | MySQL JDBC driver — connects Java to MySQL database | runtime |
| `springdoc-openapi-starter-webmvc-ui` | Auto-generates Swagger UI at `/swagger-ui.html` | compile |
| `spring-boot-starter-test` | JUnit 5, Mockito, MockMvc for unit/integration tests | test |
| `mockito-core` | Mocking framework for unit tests | test |
| `spring-boot-starter-data-jpa-test` | JPA test slice (`@DataJpaTest`) | test |
| `spring-boot-starter-webmvc-test` | MockMvc test support | test |

---

## 5. Configuration (application.properties)

```properties
spring.application.name=cblos

# Database connection — MySQL on port 3306
# createDatabaseIfNotExist=true  → auto-creates CBLOS_DB if missing
# useSSL=false                   → disables SSL (fine for local dev)
# allowPublicKeyRetrieval=true   → required for MySQL 8 auth
# serverTimezone=UTC             → avoids timezone mismatch errors
spring.datasource.url=jdbc:mysql://localhost:3306/CBLOS_DB?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=YOUR_PASSWORD
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# Hibernate DDL — 'update' means: create tables if missing, alter if schema changed
# Never use 'create' in production (drops all data on restart)
spring.jpa.hibernate.ddl-auto=update

# Prints SQL queries to console (useful for debugging)
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Uses exact Java field names as DB column names (no snake_case conversion)
spring.jpa.hibernate.naming.physical-strategy=org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl

# App runs on port 8082 (not the default 8080)
server.port=8082

# Thymeleaf — HTML template settings
spring.thymeleaf.prefix=classpath:/templates/
spring.thymeleaf.suffix=.html
spring.thymeleaf.cache=false    # disable cache so HTML edits show without restart

# Max file upload sizes
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
```

---

## 6. Database Design

Hibernate auto-creates the following tables in `CBLOS_DB`:

### Table: `LoanApplication`
| Column | Type | Description |
|---|---|---|
| `applicationId` | INT (PK, AUTO) | Unique loan application ID |
| `companyName` | VARCHAR | Name of the borrowing company |
| `loanType` | VARCHAR | e.g., Working Capital, Term Loan |
| `loanAmount` | DECIMAL | Requested loan amount |
| `annualIncome` | DECIMAL | Company's annual income (used in risk scoring) |
| `status` | ENUM | `Pending`, `Approved`, `Rejected` |
| `submissionDate` | DATE | Auto-set to today on creation |

### Table: `Approval`
| Column | Type | Description |
|---|---|---|
| `approvalId` | INT (PK, AUTO) | Unique approval record ID |
| `applicationId` | INT (FK) | Links to `LoanApplication.applicationId` |
| `approverId` | INT | ID of approver (currently unused in UI) |
| `approvalLevel` | INT | 1 = Manager, 2 = Director, 3 = Final |
| `approvalStatus` | ENUM | `Pending`, `Approved`, `Rejected` |
| `comments` | VARCHAR | Approver's remarks |
| `approvalDate` | DATE | Date of approval action |

### Table: `CreditEvaluation`
| Column | Type | Description |
|---|---|---|
| `evaluationId` | INT (PK, AUTO) | Unique evaluation ID |
| `applicationId` | INT (FK) | Links to `LoanApplication.applicationId` |
| `creditScore` | INT | Bureau score (auto-generated mock: 620–820) |
| `riskScore` | DECIMAL(5,2) | Creditworthiness score (0.0 to 1.0, higher = better) |
| `debtToIncomeRatio` | DECIMAL | loanAmount / annualIncome |
| `recommendedAction` | VARCHAR | e.g., Approve-L1, Approve-L2, Decline |
| `evaluationDate` | DATE | Date evaluation was run |

### Table: `Disbursement`
| Column | Type | Description |
|---|---|---|
| `disbursementId` | INT (PK, AUTO) | Unique disbursement ID |
| `applicationId` | INT (FK) | Links to `LoanApplication.applicationId` |
| `disbursedAmount` | DECIMAL | Amount released |
| `disbursementDate` | DATE | Date of disbursement |
| `repaymentSchedule` | TEXT | Full amortisation schedule (JSON string) |

### Table: `Document`
| Column | Type | Description |
|---|---|---|
| `documentId` | INT (PK, AUTO) | Unique document ID |
| `applicationId` | INT (FK) | Links to `LoanApplication.applicationId` |
| `filePath` | VARCHAR(255) | File name or path |
| `documentType` | VARCHAR | e.g., SUPPORTING |
| `uploadDate` | DATE | Auto-set to today |
| `isValid` | BOOLEAN | `false` by default, set to `true` after validation |

---

## 7. Backend — Java Packages & Classes

### 7.1 Entry Point

#### `CblosApplication.java`
```
Package: com.banking.cblos
```
- **Purpose:** Bootstraps the entire Spring Boot application.
- `@SpringBootApplication` — combines `@Configuration`, `@EnableAutoConfiguration`, `@ComponentScan`. Tells Spring to scan all sub-packages for components.
- `SpringApplication.run(CblosApplication.class, args)` — starts the embedded Tomcat server on port 8082.

---

### 7.2 Config Package
```
Package: com.banking.cblos.config
```

#### `SecurityConfig.java`
Configures Spring Security — the full authentication and authorization system.

| Method / Bean | Purpose |
|---|---|
| `filterChain(HttpSecurity http)` | Defines HTTP security rules: which URLs need login, login/logout pages, CSRF settings |
| `users(PasswordEncoder encoder)` | Creates 4 in-memory users (no database needed for auth) |
| `passwordEncoder()` | Returns a `BCryptPasswordEncoder` bean — passwords are hashed, never stored as plain text |

**URL Access Rules:**
- `/login`, `/css/**`, `/js/**`, `/images/**` → Public (no login needed)
- All other URLs → Require authentication

**In-Memory Users:**
| Username | Password | Role |
|---|---|---|
| `user` | `password` | USER |
| `manager` | `manager123` | MANAGER |
| `director` | `director123` | DIRECTOR |
| `admin` | `admin123` | ADMIN |

**Role-Based Approval Restrictions** (enforced in `ApprovalController`):
| Role | Allowed Levels |
|---|---|
| MANAGER | Level 1 only |
| DIRECTOR | Level 2 and Level 3 only |
| ADMIN | All levels |

#### `CorsConfig.java`
Configures Cross-Origin Resource Sharing (CORS).

| Method | Purpose |
|---|---|
| `corsConfigurer()` | Allows frontend apps on `localhost:5173`, `localhost:5174`, `localhost:3000` to call the backend APIs |

Allows all HTTP methods: GET, POST, PUT, DELETE, OPTIONS.

---

### 7.3 Model Package
```
Package: com.banking.cblos.model
```
These are JPA Entity classes — each one maps to a database table.

#### `LoanApplication.java`
- `@Entity`, `@Table(name = "LoanApplication")` — maps to the `LoanApplication` table
- Fields: `applicationId`, `companyName`, `loanType`, `loanAmount`, `annualIncome`, `status`, `submissionDate`
- `status` defaults to `LoanStatus.Pending` on creation
- `submissionDate` defaults to `LocalDate.now()` on creation
- All fields have standard getters and setters

#### `LoanStatus.java` (Enum)
```java
public enum LoanStatus { Pending, Approved, Rejected }
```

#### `Approval.java`
- Maps to the `Approval` table
- Fields: `approvalId`, `applicationId`, `approverId`, `approvalLevel`, `approvalStatus`, `comments`, `approvalDate`
- Uses `@Enumerated(EnumType.STRING)` so the status is stored as text ("Approved") not a number

#### `ApprovalStatus.java` (Enum)
```java
public enum ApprovalStatus { Pending, Approved, Rejected }
```

#### `CreditEvaluation.java`
- Maps to the `CreditEvaluation` table
- Fields: `evaluationId`, `applicationId`, `creditScore`, `riskScore`, `debtToIncomeRatio`, `recommendedAction`, `evaluationDate`
- `@JsonProperty("id")` on `getId()` — exposes `evaluationId` as `id` in the JSON response for frontend convenience

#### `Disbursement.java`
- Maps to the `Disbursement` table
- `repaymentSchedule` is stored as a `TEXT` column (JSON string of amortisation rows)

#### `Document.java`
- Maps to the `Document` table
- Has both a raw `applicationId` integer field AND a `@ManyToOne` JPA relationship to `LoanApplication`
- `isValid` defaults to `false` — set to `true` when the document is validated via API

#### `dto/DisbursementRequest.java`
- Not a database entity — just a **Data Transfer Object** for the disbursement API input
- Fields: `appId`, `amount`, `months`, `annualRate`

---

### 7.4 Repository Package
```
Package: com.banking.cblos.repository
```
All repositories extend `JpaRepository<Entity, ID>` which provides these built-in methods for free:

| Method | What it does |
|---|---|
| `save(entity)` | INSERT or UPDATE a record |
| `findById(id)` | SELECT by primary key, returns `Optional<T>` |
| `findAll()` | SELECT all records |
| `deleteById(id)` | DELETE by primary key |
| `existsById(id)` | Returns true/false if record exists |
| `count()` | Returns total number of records |

#### `LoanApplicationRepository.java`
- No custom methods — relies entirely on the built-in JPA methods above.

#### `ApprovalRepository.java`
Custom methods (Spring Data JPA generates SQL from method names automatically):

| Method | Generated SQL |
|---|---|
| `findByApplicationId(Integer appId)` | `SELECT * FROM Approval WHERE applicationId = ?` |
| `existsByApplicationIdAndApprovalLevelAndApprovalStatus(appId, level, status)` | `SELECT COUNT(*) > 0 FROM Approval WHERE applicationId=? AND approvalLevel=? AND approvalStatus=?` — used to check if Level 1 was approved before allowing Level 2 |

#### `CreditEvaluationRepository.java`
| Method | Generated SQL |
|---|---|
| `findFirstByApplicationIdOrderByEvaluationDateDesc(Integer appId)` | `SELECT TOP 1 * FROM CreditEvaluation WHERE applicationId=? ORDER BY evaluationDate DESC` — gets the most recent evaluation |

#### `DisbursementRepository.java`
| Method | Generated SQL |
|---|---|
| `findByApplicationId(Integer appId)` | `SELECT * FROM Disbursement WHERE applicationId = ?` |

#### `DocumentRepository.java`
| Method | Generated SQL |
|---|---|
| `findByApplicationId(Integer appId)` | `SELECT * FROM Document WHERE applicationId = ?` |
| `findByLoanApplication_ApplicationId(Integer appId)` | Same via JPA join through the `@ManyToOne` relationship |

---

### 7.5 Service Package
```
Package: com.banking.cblos.service
```
Services contain all the **business logic**. Controllers call services; services call repositories.

#### `CreditEvaluationService.java`

| Method | Description |
|---|---|
| `evaluateCredit(LoanApplication app)` | Main method: fetches bureau score, computes risk score, calculates DTI, determines grade/recommendation, saves to DB. Returns the saved `CreditEvaluation` object. |
| `getLatest(Integer appId)` | Returns the most recent credit evaluation for an application |
| `calculateInternalRiskScore(Integer creditScore)` | Helper: maps a credit score (300–850) to a risk percentage (0–100, higher = riskier). Used in unit tests. |
| `fetchExternalCreditScore(String companyName)` | **Private.** Simulates a bureau API call. Uses the company name's hash code to deterministically return a score in the range 620–820. |
| `computeRiskScore(LoanApplication app, int bureauScore)` | **Private.** Computes creditworthiness score (0.0–1.0). See [Section 11](#11-risk-scoring-algorithm) for full details. |
| `computeDebtToIncome(LoanApplication app)` | **Private.** Calculates `loanAmount / annualIncome`, rounded to 2 decimal places. |
| `gradeFromScore(double score)` | **Private.** Converts numeric score to letter grade (A/B/C/D/E). |
| `recommendationFromGrade(String grade)` | **Private.** Maps grade to recommendation string (e.g., A → "Approve-L1"). |

#### `ApprovalService.java`

| Method | Description |
|---|---|
| `processApproval(Integer appId, Integer level, boolean isApproved, String comments)` | Core approval logic: validates level ordering (L1 must come before L2), saves an `Approval` record, updates `LoanApplication.status` to Approved or Rejected. Returns a status message string. |
| `isLevel2Required(Integer appId)` | Reads the latest `CreditEvaluation.recommendedAction` for this application. Returns `false` (L2 not needed) only if recommendation is exactly `"Approve-L1"`. Otherwise returns `true`. |

**Business Rules in `processApproval`:**
1. If submitting Level 2, checks Level 1 was already approved — if not, returns an error.
2. If submitting Level 2, checks if L2 is actually required — if not, returns an error.
3. Any rejection at any level → sets loan status to `Rejected`.
4. Level 1 approval when L2 not needed → sets loan to `Approved` immediately.
5. Level 1 approval when L2 needed → returns message to proceed to Director.
6. Level 2 approval → sets loan to `Approved`, ready for disbursement.

#### `DisbursementService.java`

| Method | Description |
|---|---|
| `initiateDisbursementWithInterest(appId, amount, months, annualRate)` | Main disbursement method. Validates the loan is Approved, amount ≤ loan amount, tenure 1–360 months, rate > 0 and ≤ 50%. Builds the EMI schedule and saves the disbursement. |
| `buildAmortization(principal, annualRate, months, firstDueDate)` | **Private.** Generates a complete month-by-month reducing-balance EMI schedule. See [Section 12](#12-loan-amortization-emi-algorithm). |
| `toJson(Object o)` | **Private.** Serializes the amortization schedule list to a JSON string using Jackson `ObjectMapper`. |

#### `DocumentService.java`

| Method | Description |
|---|---|
| `storeFile(MultipartFile file)` | Validates file type (only PDF and Excel allowed), creates the `uploads/` directory if it doesn't exist, copies the file to disk, returns the file path. |

---

### 7.6 Controller Package
```
Package: com.banking.cblos.controller
```
Controllers are the entry points for all HTTP requests.

#### `AuthController.java`
| HTTP | URL | Description |
|---|---|---|
| GET | `/login` | Returns the `login.html` Thymeleaf template. The POST `/login` is handled automatically by Spring Security. |

#### `DashboardController.java`
| HTTP | URL | Description |
|---|---|---|
| GET | `/` or `/dashboard` | Returns the `dashboard.html` template |

#### `PageController.java`
Routes for all module pages — each method simply returns the template name.
| HTTP | URL | Template returned |
|---|---|---|
| GET | `/loans` | `loans.html` |
| GET | `/evaluate` | `evaluate.html` |
| GET | `/approve` | `approve.html` |
| GET | `/documents` | `documents.html` |
| GET | `/disburse` | `disburse.html` |
| GET | `/reports` | `reports.html` |

#### `LoanApplicationController.java`
Base path: `/api/loans`

| HTTP | URL | Method | Description |
|---|---|---|---|
| GET | `/api/loans` | `getAllApplications()` | Returns list of all loan applications |
| POST | `/api/loans/submit` | `submitApplication(@RequestBody)` | Creates a new loan application. Status defaults to `Pending`. |
| GET | `/api/loans/track/{applicationId}` | `trackApplicationStatus()` | Returns single application by ID for status tracking |
| GET | `/api/loans/details/{applicationId}` | `viewApplicationDetails()` | Returns full application details by ID |

#### `ApprovalController.java`
Base path: `/api/approvals`

| HTTP | URL | Method | Description |
|---|---|---|---|
| POST | `/api/approvals/process` | `processApproval()` | Core approval endpoint. Accepts `appId`, `level`, `approved` (true/false), `comments`. Role-checked. |
| POST | `/api/approvals/approve` | `approveLoan()` | Shortcut for approve=true. Role-checked. |
| POST | `/api/approvals/reject` | `rejectLoan()` | Shortcut for approve=false. Role-checked. |
| GET | `/api/approvals/status/{appId}` | `viewApprovalStatus()` | Returns all approval records for an application |
| GET | `/api/approvals/needs-level2/{appId}` | `checkIfLevel2Required()` | Returns true/false whether Director approval is required |

> **Role enforcement** is done in `checkRoleForLevel(Authentication auth, int level)` — a private helper that reads the logged-in user's authorities and rejects the request with HTTP 403 if the level doesn't match their role.

#### `CreditEvaluationController.java`
Base path: `/api/credit-evaluations`

| HTTP | URL | Method | Description |
|---|---|---|---|
| POST | `/api/credit-evaluations/run/{appId}` | `runEvaluation()` | Triggers full credit evaluation for the given application. Saves and returns the `CreditEvaluation` result. |
| GET | `/api/credit-evaluations/risk-score/{appId}` | `getRiskScore()` | Returns only the risk score decimal for the latest evaluation |
| GET | `/api/credit-evaluations/{appId}/latest` | `getLatestEvaluation()` | Returns the full latest `CreditEvaluation` object |

#### `DisbursementController.java`
Base path: `/api/disbursements`

| HTTP | URL | Method | Description |
|---|---|---|---|
| POST | `/api/disbursements/initiate` | `initiateDisbursement()` | Creates a disbursement record directly (simple save, no EMI logic) |
| GET | `/api/disbursements/track/{appId}` | `trackDisbursement()` | Returns all disbursements for an application |
| GET | `/api/disbursements/report/{appId}` | `generateDisbursementReport()` | Returns a plain-text report of disbursements |

#### `DocumentController.java`
Base path: `/api/documents`

| HTTP | URL | Method | Description |
|---|---|---|---|
| POST | `/api/documents/upload` | `uploadDocument()` | Saves a document record (JSON body) to the database |
| POST | `/api/documents/validate/{documentId}` | `validateDocument()` | Sets `isValid = true` for the document |
| GET | `/api/documents/uploaded/{appId}` | `viewUploadedDocuments()` | Returns documents via JPA join relationship |
| POST | `/api/documents/link` | `linkDocument()` | Creates a document record linked to an application |
| GET | `/api/documents/application/{appId}` | `getDocumentsByApplication()` | Returns documents by raw `applicationId` field |

#### `ReportingController.java`
Base path: `/api/reports`

| HTTP | URL | Method | Description |
|---|---|---|---|
| GET | `/api/reports/disbursements` | `getDisbursementReport()` | Returns all `Approval` records (used as a summary report) |
| GET | `/api/reports/loan-status-stats` | `getStatusStats()` | Returns a `Map<String, Long>` of status name to count, e.g. `{"Pending": 5, "Approved": 3}` |

---

## 8. Frontend — Templates & Static Files

### 8.1 Thymeleaf Templates

Thymeleaf is a server-side template engine. HTML files are rendered by Spring before being sent to the browser. Special `th:` and `sec:` attributes are processed on the server.

**Common Thymeleaf attributes used:**

| Attribute | Purpose | Example |
|---|---|---|
| `th:href="@{/css/cblos.css}"` | Context-aware URL — adds the app's base path automatically | `<link th:href="@{/css/cblos.css}">` |
| `th:action="@{/login}"` | Form action with context path | `<form th:action="@{/login}">` |
| `th:if="${param.error}"` | Show element only if `?error` is in the URL | Show "Invalid credentials" banner |
| `sec:authentication="name"` | Prints the logged-in username | `Welcome, <span sec:authentication="name">` |
| `sec:authorize="hasRole('MANAGER')"` | Show/hide HTML elements by role | Show Level 1 option only to managers |
| `th:block` | A container that renders its content but leaves no HTML tag | Used to wrap `sec:authorize` blocks |

#### `login.html`
- Single-page login form, uses Spring Security's built-in form login mechanism
- Shows error alert if `?error` is in URL (wrong password)
- Shows info alert if `?logout` is in URL (after logout)
- Form POSTs to `/login` — Spring Security handles this POST automatically

#### `dashboard.html`
- Displays logged-in username via `sec:authentication="name"`
- Quick Statistics section: calls `GET /api/loans` on load, counts Pending/Approved/Rejected, colours each stat card (green/orange/red)
- Feature grid: 6 clickable cards that navigate to each module

#### `loans.html`
- Tab-based layout with two tabs: View All / Submit New
- **View All tab**: calls `GET /api/loans`, renders results using `createTable()` from utils.js
- **Submit New tab**: form with Company Name, Loan Type, Loan Amount, Annual Income fields; POSTs to `POST /api/loans/submit`

#### `evaluate.html`
- Dropdown to select an application (loaded from `GET /api/loans`)
- "Run Evaluation" button calls `POST /api/credit-evaluations/run/{appId}`
- Displays Risk Score, DTI Ratio, Recommendation, and a Risk Level badge
- **Risk Level logic** (fixed to match the scoring direction):
  - ≥ 0.85 → 🟢 LOW RISK (Grade A)
  - ≥ 0.75 → 🟡 LOW-MEDIUM (Grade B)
  - ≥ 0.60 → 🟠 MEDIUM (Grade C)
  - ≥ 0.45 → 🔴 HIGH (Grade D)
  - < 0.45 → 🔴 VERY HIGH (Grade E)

#### `approve.html`
- Application dropdown, Level dropdown (filtered by role via `sec:authorize`), Approve/Reject radio, Comments textarea
- **Level dropdown** shows only roles-permitted options:
  - Manager → Level 1 only
  - Director → Level 2 & 3 only
  - Admin → all levels
- On submit: calls `POST /api/approvals/process`
- **Recent Approvals** section: shows Approved/Pending/Rejected counts
- **Approval History** table: auto-loads when application is selected, shows row #, Level, Status (coloured badge), Comments, Date. Also shows Application ID and Company Name in a header bar.

#### `documents.html`
- Link Document form: selects application, enters document name, calls `POST /api/documents/link`
- Document list: calls `GET /api/documents/application/{appId}` on application change

#### `disburse.html`
- Disbursement form: Application, Amount, Tenure, Interest Rate fields
- Calls `POST /api/disbursements/initiate`
- Track section: loads disbursement history by application

#### `reports.html`
- Loan status statistics from `GET /api/reports/loan-status-stats`
- Disbursement report from `GET /api/reports/disbursements`

---

### 8.2 JavaScript — api.js

Central file for all backend API calls. Uses the browser's native `fetch()` API.

#### Core function: `apiCall(method, endpoint, data)`
- Constructs the full URL as `/api` + endpoint
- Sets `Content-Type: application/json` header
- If `data` is provided, serializes it as JSON body
- Throws an `Error` if the HTTP response is not 2xx

#### `LoanAPI`
| Method | Call | Description |
|---|---|---|
| `LoanAPI.getAll()` | `GET /api/loans` | Fetch all loan applications |
| `LoanAPI.submit(applicationData)` | `POST /api/loans/submit` | Submit a new application |

#### `CreditEvalAPI`
| Method | Call | Description |
|---|---|---|
| `CreditEvalAPI.run(appId)` | `POST /api/credit-evaluations/run/{appId}` | Trigger evaluation |
| `CreditEvalAPI.getLatest(appId)` | `GET /api/credit-evaluations/{appId}/latest` | Fetch latest result |

#### `ApprovalAPI`
| Method | Call | Description |
|---|---|---|
| `ApprovalAPI.process(appId, level, approved, comments)` | `POST /api/approvals/process?params...` | Submit approval decision |
| `ApprovalAPI.getByApplication(appId)` | `GET /api/approvals/status/{appId}` | Get approval history |
| `ApprovalAPI.isLevel2Required(appId)` | `GET /api/approvals/needs-level2/{appId}` | Check if L2 needed |

#### `DocumentAPI`
| Method | Call | Description |
|---|---|---|
| `DocumentAPI.link(appId, documentName)` | `POST /api/documents/link?params...` | Link a document |
| `DocumentAPI.getByApplication(appId)` | `GET /api/documents/application/{appId}` | Get documents list |

#### `DisbursementAPI`
| Method | Call | Description |
|---|---|---|
| `DisbursementAPI.initiate(data)` | `POST /api/disbursements/initiate` | Initiate disbursement |
| `DisbursementAPI.getByApplication(appId)` | `GET /api/disbursements/track/{appId}` | Get disbursements |

#### `ReportsAPI`
| Method | Call | Description |
|---|---|---|
| `ReportsAPI.getDisbursementReport()` | `GET /api/reports/disbursements` | Get report data |
| `ReportsAPI.getLoanStatusStats()` | `GET /api/reports/loan-status-stats` | Get status counts |

---

### 8.3 JavaScript — utils.js

UI helper functions shared across all pages.

| Function | Description |
|---|---|
| `showLoading(containerId)` | Shows "Loading..." inside the given element by ID |
| `showError(containerId, message)` | Shows a red error alert inside the given element |
| `showSuccess(message)` | Shows a fixed-position green toast notification that auto-disappears after 3 seconds |
| `formatDate(dateString)` | Formats an ISO date string to "Mar 6, 2026" format |
| `formatCurrency(amount)` | Formats a number to USD currency, e.g. `$50,000.00` |
| `formatPercent(value)` | Converts a decimal (e.g. 0.75) to `75.00%` |
| `getStatusBadge(status)` | Returns a coloured HTML badge span for a status string |
| `createTable(data, columns)` | Generates a full HTML `<table>` from a data array and a column definition array. Supports a `format` function per column (e.g. `formatCurrency`). Alternating row colours. |
| `clearForm(formId)` | Resets all fields in a form |
| `getFormData(formId)` | Reads a form's fields into a plain JavaScript object using `FormData` |
| `disableButton(buttonId, loading)` | Disables a button and changes its text to "Loading..." during async operations |
| `enableButton(buttonId, text)` | Re-enables a button and restores its label after async operations |
| `createCard(title, content, footer)` | Returns a styled HTML card string |
| `createFormField(name, label, type, required, placeholder)` | Generates a labelled form input field HTML string |
| `highlightJson(json)` | Pretty-prints a JSON object inside a `<pre>` tag |
| `getUrlParam(paramName)` | Reads a query string parameter from the current URL |
| `goToPage(page, params)` | Redirects to a page URL with optional query parameters |

---

### 8.4 CSS — cblos.css

Global stylesheet. Uses **CSS custom properties** (variables) for easy theming.

| Variable | Value | Used For |
|---|---|---|
| `--brand-primary` | `#0f6fff` | Headers, links, buttons, accents |
| `--brand-primary-700` | `#0b52bf` | Logo text |
| `--brand-accent` | `#00b894` | Primary action buttons (green) |
| `--brand-bg` | `#f5f7fb` | Page background |
| `--text` | `#101828` | Body text |
| `--muted` | `#667085` | Labels, secondary text |
| `--error` | `#d92027` | Error messages |
| `--info` | `#155eef` | Info banners |

**Key CSS classes:**

| Class | Description |
|---|---|
| `.topbar` | Blue navigation bar at the top of every page |
| `.container` | Centred content area, max-width 960px, 24px top margin |
| `.btn` | Base button style |
| `.btn-primary` | Green action button (brand-accent colour) |
| `.btn-back` | Small outlined blue back button (transparent bg, brand-primary border) — used on all module pages |
| `.auth-body` / `.auth-card` | Full-screen centred login card layout |
| `.alert.error` | Red alert box |
| `.alert.info` | Blue info box |
| `.stat-card.approved` | Green background stat card |
| `.stat-card.pending` | Orange background stat card |
| `.stat-card.rejected` | Red background stat card |

---

## 9. REST API Reference

**Base URL:** `http://localhost:8082`

All API endpoints require authentication (session cookie from login).

### Loan Applications
```
GET    /api/loans                          → List all applications
POST   /api/loans/submit                   → Submit new application
GET    /api/loans/track/{id}               → Track application by ID
GET    /api/loans/details/{id}             → Get application details
```

### Credit Evaluations
```
POST   /api/credit-evaluations/run/{appId}         → Run evaluation
GET    /api/credit-evaluations/risk-score/{appId}  → Get risk score only
GET    /api/credit-evaluations/{appId}/latest      → Get latest evaluation
```

### Approvals
```
POST   /api/approvals/process    ?appId=&level=&approved=&comments=  → Process approval
POST   /api/approvals/approve    ?appId=&level=&comments=            → Approve
POST   /api/approvals/reject     ?appId=&level=&comments=            → Reject
GET    /api/approvals/status/{appId}                                 → Approval history
GET    /api/approvals/needs-level2/{appId}                           → L2 required?
```

### Documents
```
POST   /api/documents/upload               → Save document record
POST   /api/documents/validate/{docId}     → Mark document as valid
GET    /api/documents/uploaded/{appId}     → List documents (via JPA relation)
POST   /api/documents/link ?appId=&documentName=  → Link document to application
GET    /api/documents/application/{appId}  → List documents (by direct ID)
```

### Disbursements
```
POST   /api/disbursements/initiate         → Create disbursement record
GET    /api/disbursements/track/{appId}    → List disbursements for application
GET    /api/disbursements/report/{appId}   → Plain-text disbursement report
```

### Reports
```
GET    /api/reports/disbursements          → Approval records summary
GET    /api/reports/loan-status-stats      → { "Pending": N, "Approved": N, "Rejected": N }
```

### Health (Spring Actuator)
```
GET    /actuator/health    → { "status": "UP" }
GET    /actuator/info      → App info
```

---

## 10. Security & Role-Based Access

Spring Security uses a **session-based** authentication model:

1. User submits username/password to `POST /login`
2. Spring Security validates against the in-memory user store
3. On success: creates an HTTP session, stores a `JSESSIONID` cookie in the browser
4. Every subsequent request: Spring reads `JSESSIONID`, loads the user's roles, checks access rules
5. On logout (`POST /logout`): session is invalidated, cookie is deleted

### Role Hierarchy Summary

| Feature | USER | MANAGER | DIRECTOR | ADMIN |
|---|---|---|---|---|
| View Dashboard | ✓ | ✓ | ✓ | ✓ |
| Submit Loan Application | ✓ | ✓ | ✓ | ✓ |
| Run Credit Evaluation | ✓ | ✓ | ✓ | ✓ |
| Level 1 Approval | ✗ | ✓ | ✗ | ✓ |
| Level 2 / Level 3 Approval | ✗ | ✗ | ✓ | ✓ |
| View Documents & Reports | ✓ | ✓ | ✓ | ✓ |

> Role enforcement on approval levels is done in `ApprovalController.checkRoleForLevel()`. The frontend additionally hides disallowed options using Thymeleaf's `sec:authorize`.

---

## 11. Risk Scoring Algorithm

**Location:** `CreditEvaluationService.computeRiskScore()`

The score measures **creditworthiness** — a higher score is **better**.

### Starting Score: **1.0** (perfect)

Deductions are applied based on risk factors:

| Risk Factor | Condition | Deduction |
|---|---|---|
| Credit Bureau Score | < 600 | −0.30 |
| Credit Bureau Score | 600 to 699 | −0.10 |
| Credit Bureau Score | ≥ 700 | −0.00 (no penalty) |
| Annual Income | < $50,000 | −0.20 |
| Loan Amount | > $100,000 | −0.10 |

> The bureau score is auto-generated from the company name hash: `620 + (hash % 201)` → range **620–820**. This means the bureau deduction is always **−0.10** (never −0.30) in the current mock.

### Grade and Recommendation Table

| Final Score | Grade | Risk Level | Recommendation |
|---|---|---|---|
| ≥ 0.85 | A | 🟢 LOW | Approve-L1 (Manager only, no Director needed) |
| ≥ 0.75 | B | 🟡 LOW-MEDIUM | Approve-L2 (Director review required) |
| ≥ 0.60 | C | 🟠 MEDIUM | Manual-Review |
| ≥ 0.45 | D | 🔴 HIGH | Manual-Review-Enhanced |
| < 0.45 | E | 🔴 VERY HIGH | Decline |

### Example Calculation

| Input | Value |
|---|---|
| Company Name | "ACME Corp" |
| Annual Income | $80,000 |
| Loan Amount | $90,000 |
| Bureau Score (generated) | ~750 (depends on hash) |

Score = 1.0 − 0.10 (bureau 700+? → no, 620–820 → 0.10) = **0.90**
→ Grade **A** → Recommendation: **Approve-L1** → 🟢 LOW RISK

---

## 12. Loan Amortization (EMI) Algorithm

**Location:** `DisbursementService.buildAmortization()`

This implements a **reducing-balance (flat-rate) EMI** calculation — the standard banking method.

### EMI Formula

$$EMI = \frac{P \times r \times (1 + r)^n}{(1 + r)^n - 1}$$

Where:
- $P$ = Principal (loan amount)
- $r$ = Monthly interest rate = Annual Rate ÷ 12 ÷ 100
- $n$ = Tenure in months

### Amortization Schedule (per month)

For each month $i$:

$$\text{Interest}_i = \text{Outstanding Balance}_{i-1} \times r$$

$$\text{Principal}_i = EMI - \text{Interest}_i$$

$$\text{Closing Balance}_i = \text{Outstanding Balance}_{i-1} - \text{Principal}_i$$

The **last installment** is adjusted to close any residual rounding difference.

### Validation Rules

| Field | Valid Range |
|---|---|
| Loan status | Must be `Approved` |
| Disbursement amount | Must be ≤ approved loan amount |
| Tenure (months) | 1 to 360 |
| Annual interest rate | > 0% and ≤ 50% |

The resulting schedule is stored as a **JSON array** in `Disbursement.repaymentSchedule` column.

---

## 13. Application Flow (End-to-End)

```
1. LOGIN
   └─ GET /login → login.html
   └─ POST /login (Spring Security) → redirect to /dashboard

2. SUBMIT LOAN APPLICATION
   └─ GET /loans → loans.html
   └─ POST /api/loans/submit { companyName, loanType, loanAmount, annualIncome }
   └─ Saved to DB with status = Pending

3. RUN CREDIT EVALUATION
   └─ GET /evaluate → evaluate.html
   └─ POST /api/credit-evaluations/run/{appId}
      ├─ Fetches mock bureau score (620–820) from company name hash
      ├─ Computes risk score (0.0–1.0) using deduction model
      ├─ Calculates Debt-to-Income ratio
      ├─ Assigns grade (A–E) and recommendation
      └─ Saves CreditEvaluation to DB, returns result to UI

4. APPROVAL WORKFLOW
   └─ GET /approve → approve.html
   
   [Manager logs in]
   └─ POST /api/approvals/process?appId=&level=1&approved=true&comments=...
      ├─ Role check: MANAGER → level 1 only ✓
      ├─ Saves Approval record (level=1, status=Approved)
      └─ If Grade A → Loan status = Approved (done)
         If Grade B/C → Returns "Proceed to Director for Level 2"
   
   [Director logs in]
   └─ POST /api/approvals/process?appId=&level=2&approved=true&comments=...
      ├─ Role check: DIRECTOR → level 2 ✓
      ├─ Checks Level 1 was already approved (in DB)
      ├─ Saves Approval record (level=2, status=Approved)
      └─ Loan status = Approved

5. DOCUMENT MANAGEMENT
   └─ GET /documents → documents.html
   └─ POST /api/documents/link?appId=&documentName=invoice.pdf
   └─ POST /api/documents/validate/{documentId}

6. DISBURSEMENT
   └─ GET /disburse → disburse.html
   └─ POST /api/disbursements/initiate { applicationId, disbursedAmount, ... }
      ├─ Validates Loan is Approved
      ├─ Builds EMI amortization schedule
      └─ Saves Disbursement with repaymentSchedule JSON to DB

7. REPORTS
   └─ GET /reports → reports.html
   └─ GET /api/reports/loan-status-stats → { Pending: N, Approved: N, Rejected: N }
```

---

## 14. How to Run the Project

### Prerequisites
- Java 21 or higher
- MySQL 8.0 running on port 3306
- Maven (or use the included `mvnw.cmd` wrapper — no installation needed)

### Step 1 — Set MySQL Password
Edit `src/main/resources/application.properties`:
```properties
spring.datasource.password=YOUR_MYSQL_ROOT_PASSWORD
```

### Step 2 — Start the Application
```powershell
# From the CBLOS project folder:
.\mvnw.cmd spring-boot:run
```
The database `CBLOS_DB` is created automatically (due to `createDatabaseIfNotExist=true`).  
All tables are created automatically by Hibernate (due to `ddl-auto=update`).

### Step 3 — Open the App
```
http://localhost:8082/login
```

### Login Credentials
| Username | Password | Can do |
|---|---|---|
| `admin` | `admin123` | Everything |
| `manager` | `manager123` | Level 1 approvals |
| `director` | `director123` | Level 2 & 3 approvals |
| `user` | `password` | View / submit |

### Step 4 — Recommended Test Flow
1. Log in as `admin` or `user` → Submit a loan application (Annual Income ≥ 50,000, Amount ≤ 100,000 for low risk)
2. Run Credit Evaluation → Confirm Grade A / LOW RISK
3. Log in as `manager` → Approve at Level 1
4. Log in as `director` → Approve at Level 2 (if required)
5. Initiate Disbursement
6. View Reports

### Build Only (no run)
```powershell
.\mvnw.cmd clean compile
```

### Run Tests
```powershell
.\mvnw.cmd test
```

---

*Documentation prepared for CBLOS v0.0.1-SNAPSHOT | Spring Boot 4.0.2 | Java 21 | MySQL 8*
