# CBLOS — Project Explanation Guide
### Corporate Banking Loan Origination System
> **Prepared:** March 8, 2026 | Spring Boot 4.0.2 | Java 21 | MySQL 8

---

## What Is CBLOS?

CBLOS is a **web-based banking back-office system** that manages the full life of a corporate loan — from the moment a company applies for a loan, through credit risk scoring, manager/director approvals, document handling, and finally money disbursement with a repayment schedule.

It is built as a **Spring Boot monolith** — the backend (Java) and frontend (HTML pages) live in the same project. There is no separate React or Angular app; the HTML is rendered by the server using **Thymeleaf**.

---

## How the Application Is Structured

The project follows the standard **MVC (Model-View-Controller)** pattern:

```
Browser
  │
  │  HTTP Request (click a button, load a page)
  ▼
Controller  ←─────── receives the request, decides what to do
  │
  ▼
Service     ←─────── contains all the business logic
  │
  ▼
Repository  ←─────── talks to the MySQL database
  │
  ▼
Database (MySQL: CBLOS_DB)
```

The **HTML templates** (Thymeleaf) are what the browser sees. They use vanilla **JavaScript** (no React/Vue) to call the backend APIs and update the page.

---

## Package Overview

```
com.banking.cblos
├── CblosApplication.java       ← Starts the application
├── config/                     ← Security and CORS settings
├── model/                      ← Database table definitions (entities) + enums + DTOs
├── repository/                 ← Database queries (CRUD operations)
├── service/                    ← Business logic
└── controller/                 ← HTTP endpoints (what the browser calls)
```

---

---

# MODULE 1 — Application Entry Point

## `CblosApplication.java`

**What it does:** This is the very first class Java runs. It boots up the entire Spring application — starts the embedded web server (Tomcat), connects to MySQL, and loads all components.

```java
@SpringBootApplication     // 1. Scans all sub-packages for @Component, @Service, @Controller
public class CblosApplication {
    public static void main(String[] args) {
        SpringApplication.run(CblosApplication.class, args);  // 2. Starts everything
    }
}
```

**Key annotation — `@SpringBootApplication`** combines three things:
- `@Configuration` — this class can define Spring beans
- `@EnableAutoConfiguration` — Spring auto-configures Hibernate, Thymeleaf, Security, etc. based on what's in `pom.xml`
- `@ComponentScan` — Spring scans all classes in `com.banking.cblos.*` and registers them

---

---

# MODULE 2 — Configuration

## `config/SecurityConfig.java`

**What it does:** Defines who can log in, what pages they can access, and which actions are allowed per role.

### Method: `filterChain(HttpSecurity http)`
```
Purpose  : Sets HTTP-level security rules
Returns  : SecurityFilterChain bean
```
- **Public URLs** (no login needed): `/login`, `/css/**`, `/js/**`, `/images/**`
- **Protected URLs** (must be logged in): everything else — `/api/**`, `/dashboard`, `/loans`, etc.
- **Login page**: `GET /login` shows the form; `POST /login` Spring Security handles automatically
- **After login**: redirects to `/dashboard`
- **After logout**: deletes the `JSESSIONID` cookie, redirects to `/login?logout=true`
- **CSRF disabled**: cross-site request forgery protection is turned off (safe for internal apps, but should be enabled for public-facing apps)

### Method: `users(PasswordEncoder encoder)`
```
Purpose  : Creates 4 hardcoded users stored in memory (not in the database)
Returns  : UserDetailsService bean
```
| Username | Password | Role |
|---|---|---|
| `user` | `password` | ROLE_USER |
| `manager` | `manager123` | ROLE_MANAGER |
| `director` | `director123` | ROLE_DIRECTOR |
| `admin` | `admin123` | ROLE_ADMIN |

Passwords are encoded with BCrypt before storing (so `manager123` is never stored as plain text).

### Method: `passwordEncoder()`
```
Purpose  : Creates a BCryptPasswordEncoder bean used to hash passwords
Returns  : PasswordEncoder bean
```
BCrypt is a one-way hashing algorithm. Every login attempt hashes the submitted password and compares it to the stored hash.

---

## `config/CorsConfig.java`

**What it does:** Allows frontend apps running on different ports to call the backend APIs without being blocked by the browser's Same-Origin Policy.

- Allowed origins: `http://localhost:5173`, `http://localhost:5174`, `http://localhost:3000`
- Allowed methods: GET, POST, PUT, DELETE, OPTIONS
- This is only relevant if you run a separate frontend (like a React dev server). For the Thymeleaf pages served from port 8082, CORS is not needed.

---

---

# MODULE 3 — Data Models

## `model/LoanApplication.java`

**What it does:** Defines the `LoanApplication` database table. Every loan request submitted by a user creates one row in this table.

```
Table: LoanApplication
```

| Field | Type | Explanation |
|---|---|---|
| `applicationId` | Integer (PK, AUTO) | Auto-generated unique ID for each loan application |
| `companyName` | String | The name of the company applying for the loan |
| `loanType` | String | Type of loan, e.g. "Working Capital", "Term Loan" |
| `loanAmount` | BigDecimal | The amount of money being requested |
| `annualIncome` | BigDecimal | Company's annual income (used in risk scoring) |
| `status` | LoanStatus | Current state: `Pending`, `Approved`, or `Rejected` |
| `submissionDate` | LocalDate | Auto-set to today's date when a new application is created |

**Default values set in the class:**
- `status = LoanStatus.Pending` — every new application starts as Pending
- `submissionDate = LocalDate.now()` — always recorded at the time of submission

---

## `model/LoanStatus.java`

**What it does:** An enum (fixed set of values) that represents the possible states of a loan.

```java
public enum LoanStatus {
    Pending,    // Just submitted, waiting for evaluation and approval
    Approved,   // Fully approved — ready for disbursement
    Rejected    // Rejected at any stage — no further action needed
}
```

---

## `model/Approval.java`

**What it does:** Records each approval decision made on a loan. A single loan can have multiple approval rows (one for Level 1, one for Level 2).

```
Table: Approval
```

| Field | Type | Explanation |
|---|---|---|
| `approvalId` | Integer (PK, AUTO) | Unique ID for this approval record |
| `applicationId` | Integer | Which loan application this decision is for |
| `approverId` | Integer | ID of the person who approved (not used in UI currently) |
| `approvalLevel` | Integer | 1 = Manager level, 2 = Director level, 3 = Final |
| `approvalStatus` | ApprovalStatus | `Pending`, `Approved`, or `Rejected` |
| `comments` | String | Remarks written by the approver |
| `approvalDate` | LocalDate | Date the approval action was taken |

---

## `model/ApprovalStatus.java`

```java
public enum ApprovalStatus {
    Pending,    // Decision not yet made
    Approved,   // Approved at this level
    Rejected    // Rejected at this level
}
```

---

## `model/CreditEvaluation.java`

**What it does:** Stores the result of running the credit evaluation algorithm on a loan application.

```
Table: CreditEvaluation
```

| Field | Type | Explanation |
|---|---|---|
| `evaluationId` | Integer (PK, AUTO) | Unique ID for this evaluation |
| `applicationId` | Integer | Which loan this evaluation belongs to |
| `creditScore` | Integer | Bureau score (620–820 in mock, higher = better credit history) |
| `riskScore` | BigDecimal | Overall creditworthiness (0.0 to 1.0, higher = safer to lend) |
| `debtToIncomeRatio` | BigDecimal | loanAmount ÷ annualIncome (lower = less risky) |
| `recommendedAction` | String | What the system recommends, e.g. "Approve-L1", "Decline" |
| `evaluationDate` | LocalDate | Date this evaluation was run |

> **Important fix that was made:** `debtToIncomeRatio` and `recommendedAction` originally had `@Transient` on them, which meant they were never saved to the database. This caused `isLevel2Required()` to always return `true`. The `@Transient` annotations were removed to fix this.

---

## `model/Disbursement.java`

**What it does:** Records a loan disbursement — when money is actually released to the company, along with the full repayment schedule.

```
Table: Disbursement
```

| Field | Type | Explanation |
|---|---|---|
| `disbursementId` | Integer (PK, AUTO) | Unique ID |
| `applicationId` | Integer | Which loan was disbursed |
| `disbursedAmount` | BigDecimal | The amount of money released |
| `disbursementDate` | LocalDate | Date the money was sent |
| `repaymentSchedule` | String (TEXT) | A JSON string containing the full month-by-month EMI table |

---

## `model/Document.java`

**What it does:** Tracks documents (like invoices, bank statements) linked to a loan application.

```
Table: Document
```

| Field | Type | Explanation |
|---|---|---|
| `documentId` | Integer (PK, AUTO) | Unique ID |
| `applicationId` | Integer | The loan this document belongs to (direct FK) |
| `loanApplication` | LoanApplication | JPA relationship object (`@ManyToOne` — many documents belong to one loan) |
| `filePath` | String | File name or path on disk |
| `documentType` | String | e.g. "SUPPORTING" |
| `uploadDate` | LocalDate | Auto-set to today |
| `isValid` | Boolean | Starts as `false`; set to `true` after document is verified |

---

## `model/dto/DisbursementRequest.java`

**What it does:** A simple data holder (DTO — Data Transfer Object) used when the frontend sends disbursement data to the backend. It is NOT a database table.

```
Fields: appId, amount, months, annualRate
```
This allows the API to receive structured data from the frontend without needing to pass it as individual URL parameters.

---

---

# MODULE 4 — Repositories

Repositories are the layer that talks to the database. They extend `JpaRepository`, which gives them standard database methods automatically:

| Auto-generated method | What it does |
|---|---|
| `save(entity)` | INSERT a new row or UPDATE an existing one |
| `findById(id)` | SELECT one row by primary key |
| `findAll()` | SELECT all rows in the table |
| `deleteById(id)` | DELETE one row by primary key |
| `existsById(id)` | Returns `true` if a row with that ID exists |
| `count()` | Returns total number of rows |

---

## `repository/LoanApplicationRepository.java`

**Extends:** `JpaRepository<LoanApplication, Integer>`

No custom methods — all interactions use the built-in methods above (`save`, `findAll`, `findById`).

---

## `repository/ApprovalRepository.java`

**Extends:** `JpaRepository<Approval, Integer>`

Spring Data JPA automatically generates the SQL for these methods based on their names:

### `findByApplicationId(Integer appId)`
```
SQL: SELECT * FROM Approval WHERE applicationId = ?
```
Returns a list of all approval records for a given loan application. Used to display the approval history table on the Approve page.

### `existsByApplicationIdAndApprovalLevelAndApprovalStatus(Integer appId, Integer level, ApprovalStatus status)`
```
SQL: SELECT COUNT(*) > 0 FROM Approval WHERE applicationId=? AND approvalLevel=? AND approvalStatus=?
```
Returns `true` or `false`. Used to check: "Has this application already been approved at Level 1?" before allowing a Level 2 submission.

### `findAll()`
Built-in. Used by the Reports module to return all approval records.

---

## `repository/CreditEvaluationRepository.java`

**Extends:** `JpaRepository<CreditEvaluation, Integer>`

### `findFirstByApplicationIdOrderByEvaluationDateDesc(Integer appId)`
```
SQL: SELECT * FROM CreditEvaluation WHERE applicationId=? ORDER BY evaluationDate DESC LIMIT 1
```
Gets the **most recent** credit evaluation for a loan. Used because the same loan can be evaluated multiple times — we always want the latest result.

---

## `repository/DisbursementRepository.java`

**Extends:** `JpaRepository<Disbursement, Integer>`

### `findByApplicationId(Integer appId)`
```
SQL: SELECT * FROM Disbursement WHERE applicationId = ?
```
Returns all disbursements for a loan application.

---

## `repository/DocumentRepository.java`

**Extends:** `JpaRepository<Document, Integer>`

### `findByApplicationId(Integer appId)`
```
SQL: SELECT * FROM Document WHERE applicationId = ?
```
Fetches documents using the plain integer `applicationId` column.

### `findByLoanApplication_ApplicationId(Integer appId)`
```
SQL: SELECT * FROM Document d JOIN LoanApplication l ON d.applicationId = l.applicationId WHERE l.applicationId = ?
```
Same result, but uses the JPA `@ManyToOne` relationship. The underscore (`_`) in the method name tells Spring Data to "navigate" through the `loanApplication` relationship object to reach `applicationId`.

---

---

# MODULE 5 — Services

Services contain all the **business logic** — the rules of how the system works. Controllers call services; services call repositories.

---

## `service/CreditEvaluationService.java`

**Purpose:** Runs the credit risk analysis on a loan application.

---

### `evaluateCredit(LoanApplication app)` — PUBLIC
```
Input   : A LoanApplication entity
Returns : CreditEvaluation (saved to database)
```
This is the main method that orchestrates the full evaluation:
1. Calls `fetchExternalCreditScore()` to get the bureau score
2. Calls `computeRiskScore()` to calculate the 0–1 score
3. Calls `computeDebtToIncome()` to calculate the DTI ratio
4. Calls `gradeFromScore()` to get grade A/B/C/D/E
5. Calls `recommendationFromGrade()` to get the action string
6. Builds a `CreditEvaluation` object with all results
7. Sets today's date as the evaluation date
8. Saves to the database and returns the saved record

---

### `getLatest(Integer appId)` — PUBLIC
```
Input   : Application ID
Returns : The most recent CreditEvaluation for that application (or null)
```
Simple delegation — calls `evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(appId)`.

---

### `calculateInternalRiskScore(Integer creditScore)` — PUBLIC
```
Input   : A credit score integer (300–850)
Returns : A risk percentage (0–100, higher = MORE risky)
```
Maps the credit score to an inverted risk scale:
- Credit score 850 → 0% risk (excellent)
- Credit score 300 → 100% risk (terrible)
- Formula: `risk = (850 - creditScore) / 550 * 100`

> This method is mainly used in unit tests (`CreditEvaluationServiceTest`), not in the main UI flow.

---

### `fetchExternalCreditScore(String companyName)` — PRIVATE
```
Input   : Company name string
Returns : An integer between 620 and 820
```
In a real system, this would call an external credit bureau API (CIBIL, Experian, etc.). Here it is mocked:
```java
int base = Math.abs(companyName.hashCode());
return 620 + (base % 201);   // always 620..820
```
The hash makes it **deterministic** — the same company name always returns the same score, so evaluations are consistent.

---

### `computeRiskScore(LoanApplication app, int bureauScore)` — PRIVATE
```
Input   : The loan application and the bureau score
Returns : A double between 0.0 and 1.0 (higher = better creditworthiness)
```
Starts at **1.0** (perfect) and subtracts penalties:

| Condition | Penalty |
|---|---|
| Bureau score < 600 | −0.30 |
| Bureau score 600–699 | −0.10 |
| Annual income < $50,000 | −0.20 |
| Loan amount > $100,000 | −0.10 |

The result is clamped between 0.0 and 1.0 and rounded to 2 decimal places.

---

### `computeDebtToIncome(LoanApplication app)` — PRIVATE
```
Input   : Loan application
Returns : BigDecimal (loan amount ÷ annual income)
```
Example: loan = $60,000, income = $80,000 → DTI = 0.75 (75%)
A higher DTI means the borrower is taking on more debt relative to their income — a risk signal.

---

### `gradeFromScore(double score)` — PRIVATE
```
Input   : Risk score (0.0–1.0)
Returns : Grade letter string "A", "B", "C", "D", or "E"
```
| Score | Grade | Meaning |
|---|---|---|
| ≥ 0.85 | A | Excellent — low risk |
| ≥ 0.75 | B | Good — low-medium risk |
| ≥ 0.60 | C | Fair — medium risk |
| ≥ 0.45 | D | Poor — high risk |
| < 0.45 | E | Very poor — very high risk |

---

### `recommendationFromGrade(String grade)` — PRIVATE
```
Input   : Grade letter ("A"–"E")
Returns : Recommendation string
```
| Grade | Recommendation | What it means |
|---|---|---|
| A | `Approve-L1` | Manager alone can approve, no Director needed |
| B | `Approve-L2` | Manager approves first, then Director must also approve |
| C | `Manual-Review` | Needs human review outside the system |
| D | `Manual-Review-Enhanced` | Needs intensive human review |
| E | `Decline` | System recommends rejection |

---

## `service/ApprovalService.java`

**Purpose:** Manages the multi-level approval workflow for loans.

---

### `isLevel2Required(Integer appId)` — PUBLIC
```
Input   : Application ID
Returns : boolean — true if Director approval is needed
```
Fetches the latest credit evaluation for this application and reads `recommendedAction`. 
- If recommendation is exactly `"Approve-L1"` → returns `false` (only Manager needed)
- If recommendation is anything else (Approve-L2, Manual-Review, Decline) → returns `true`
- If no evaluation exists yet → returns `true` (safe default)

---

### `processApproval(Integer appId, Integer level, boolean isApproved, String comments)` — PUBLIC
```
Input   : appId (which loan), level (1 or 2), isApproved (true/false), comments (text)
Returns : A result message string describing what happened
```
This is the core approval logic. Steps:

**If submitting Level 2:**
1. Checks Level 1 was already approved — if not, returns error `"Level 1 approval required first!"`
2. Checks if Level 2 is actually required — if not, returns error `"Already fully approved at Level 1"`

**Saving the decision:**
3. Creates a new `Approval` record with the level, status (Approved/Rejected), comments, and today's date
4. Saves it to the database

**Updating the loan status:**
5. If `isApproved = false` → sets loan to `LoanStatus.Rejected`, returns `"Loan rejected at Level N"`
6. If `isApproved = true` AND Level 1 AND Level 2 IS required → keeps loan as Pending, returns `"Proceed to Director for Level 2 approval"`
7. If `isApproved = true` AND Level 1 AND Level 2 NOT required → sets loan to `LoanStatus.Approved`, done
8. If `isApproved = true` AND Level 2 → sets loan to `LoanStatus.Approved`, fully approved

---

## `service/DisbursementService.java`

**Purpose:** Handles loan money release with a full EMI (Equated Monthly Installment) repayment schedule.

---

### `initiateDisbursementWithInterest(appId, amount, months, annualRate)` — PUBLIC
```
Input   : appId, disbursement amount, number of months, annual interest rate (%)
Returns : Saved Disbursement entity with the full schedule
```
**Validation checks:**
1. Loan must exist
2. Loan status must be `Approved` (cannot disburse a Pending or Rejected loan)
3. Amount must be ≤ the approved loan amount
4. Months must be between 1 and 360
5. Annual rate must be > 0% and ≤ 50%

**After validation:**
6. Calls `buildAmortization()` to compute the month-by-month schedule
7. Serializes the schedule to JSON using `toJson()`
8. Saves and returns the `Disbursement` entity

---

### `buildAmortization(principal, annualRate, months, firstDueDate)` — PRIVATE
```
Input   : Loan principal, annual rate %, number of months, first payment date
Returns : List of AmRow objects (one per month)
```
**EMI formula (reducing-balance method):**

$$EMI = \frac{P \times r \times (1 + r)^n}{(1 + r)^n - 1}$$

Where `r` = annualRate ÷ 12 ÷ 100 (monthly rate), `n` = total months

**For each month:**
- `Interest = Outstanding Balance × monthly rate`
- `Principal paid = EMI − Interest`
- `Closing Balance = Opening Balance − Principal paid`

The **last installment** is adjusted to close any residual rounding difference, so the final balance is exactly zero.

Each month's row (`AmRow`) contains: `installmentNo`, `dueDate`, `openingBalance`, `interestComponent`, `principalComponent`, `installment`, `closingBalance`.

---

### `toJson(Object o)` — PRIVATE
```
Input   : Any Java object
Returns : JSON string representation
```
Uses Jackson `ObjectMapper` to serialize the `List<AmRow>` to a JSON string that is stored in the `repaymentSchedule` TEXT column.

---

## `service/DocumentService.java`

**Purpose:** Handles physical file uploads to the server's `uploads/` directory.

---

### `storeFile(MultipartFile file)` — PUBLIC
```
Input   : A file uploaded from the browser
Returns : The file path where it was saved
Throws  : IllegalArgumentException if file type is not PDF or Excel
          IOException if file cannot be written to disk
```
**Steps:**
1. Creates `uploads/` directory if it doesn't already exist
2. Checks content type — only `application/pdf` and Excel (`.xlsx`) files are allowed
3. Copies the file to `uploads/{originalFilename}`, overwriting if a file with the same name exists
4. Returns the full path as a string

---

---

# MODULE 6 — Controllers

Controllers are the **HTTP request handlers** — they receive calls from the browser, call the appropriate service, and return the result.

---

## `controller/AuthController.java`

**Route prefix:** `/login`

### `GET /login` → `showLoginPage()`
```
Returns : "login" — tells Spring to render templates/login.html
```
Note: The `POST /login` endpoint that processes the login form is handled **automatically** by Spring Security — you don't write code for it.

---

## `controller/DashboardController.java`

**Routes:** `/` and `/dashboard`

### `GET /` or `GET /dashboard` → `showDashboard()`
```
Returns : "dashboard" — renders templates/dashboard.html
```

---

## `controller/PageController.java`

Handles navigation to all module pages. Each method just returns the template name.

| Method | HTTP | URL | Template |
|---|---|---|---|
| `loansPage()` | GET | `/loans` | `loans.html` |
| `evaluatePage()` | GET | `/evaluate` | `evaluate.html` |
| `approvePage()` | GET | `/approve` | `approve.html` |
| `documentsPage()` | GET | `/documents` | `documents.html` |
| `disbursePage()` | GET | `/disburse` | `disburse.html` |
| `reportsPage()` | GET | `/reports` | `reports.html` |

---

## `controller/LoanApplicationController.java`

**Route prefix:** `/api/loans`

### `GET /api/loans` → `getAllApplications()`
```
Returns : JSON array of all LoanApplication records
Used by : Dashboard (to count stats), Loans page (to display table), Evaluate/Approve/Disburse pages (to populate dropdown)
```

### `POST /api/loans/submit` → `submitApplication(@RequestBody)`
```
Input   : JSON body — { companyName, loanType, loanAmount, annualIncome }
Returns : The saved LoanApplication with its auto-generated applicationId
Action  : Saves to database; status defaults to Pending, submissionDate to today
```

### `GET /api/loans/track/{applicationId}` → `trackApplicationStatus()`
```
Input   : applicationId in URL path
Returns : Single LoanApplication JSON, or 404 if not found
```

### `GET /api/loans/details/{applicationId}` → `viewApplicationDetails()`
```
Same as /track — returns full application details by ID
```

---

## `controller/ApprovalController.java`

**Route prefix:** `/api/approvals`

This controller is security-aware — it injects `Authentication` (the logged-in user) to enforce role-based rules.

### Private Helper: `checkRoleForLevel(Authentication auth, int level)`
```
Input   : The logged-in user's authentication object, requested approval level
Returns : null if allowed, or an error message string if blocked
```
Rules enforced:
- ADMIN → can approve any level (always returns `null`)
- MANAGER → only level 1 allowed (error if level ≠ 1)
- DIRECTOR → only level 2 or 3 allowed (error if level = 1)

### `POST /api/approvals/process` → `processApproval()`
```
Params  : appId, level, approved (true/false), comments
Action  : Checks role, then delegates to approvalService.processApproval()
Returns : Result message string (200 OK) or error message (403 Forbidden)
```

### `POST /api/approvals/approve` → `approveLoan()`
```
Params  : appId, level, comments
Action  : Same as /process but always sets approved=true (shortcut for approve button)
Returns : Result message or 403
```

### `POST /api/approvals/reject` → `rejectLoan()`
```
Params  : appId, level, comments
Action  : Same as /process but always sets approved=false (shortcut for reject button)
Returns : Result message or 403
```

### `GET /api/approvals/status/{appId}` → `viewApprovalStatus()`
```
Returns : JSON array of all Approval records for this application
Used by : Approve page — to show approval history table
```

### `GET /api/approvals/needs-level2/{appId}` → `checkIfLevel2Required()`
```
Returns : true or false (boolean JSON)
Used by : Approve page — to conditionally show Level 2 option
```

---

## `controller/CreditEvaluationController.java`

**Route prefix:** `/api/credit-evaluations`

### `POST /api/credit-evaluations/run/{appId}` → `runEvaluation()`
```
Input   : appId in URL path
Action  : Looks up the LoanApplication, calls evalService.evaluateCredit(app)
Returns : Full CreditEvaluation JSON (saved to DB), or 404 if app not found
```

### `GET /api/credit-evaluations/risk-score/{appId}` → `getRiskScore()`
```
Returns : Just the riskScore BigDecimal value (e.g. 0.80)
Used by : When only the score number is needed without the full evaluation object
```

### `GET /api/credit-evaluations/{appId}/latest` → `getLatestEvaluation()`
```
Returns : The most recent full CreditEvaluation object for this application, or 404
Used by : Evaluate page — to show results after running the evaluation
```

---

## `controller/DisbursementController.java`

**Route prefix:** `/api/disbursements`

### `POST /api/disbursements/initiate` → `initiateDisbursement()`
```
Input   : JSON body — { applicationId, disbursedAmount, disbursementDate, repaymentSchedule }
Action  : Saves the Disbursement entity directly to the database
Returns : Saved Disbursement JSON, or 400 if save fails
```

### `GET /api/disbursements/track/{appId}` → `trackDisbursement()`
```
Returns : JSON array of all Disbursement records for this application
Used by : Disburse page — to show disbursement history
```

### `GET /api/disbursements/report/{appId}` → `generateDisbursementReport()`
```
Returns : Plain text report string showing amounts and dates for all disbursements
```

---

## `controller/DocumentController.java`

**Route prefix:** `/api/documents`

### `POST /api/documents/upload` → `uploadDocument()`
```
Input   : JSON body — Document object
Action  : Saves document record to database
Returns : Saved Document JSON
```

### `POST /api/documents/validate/{documentId}` → `validateDocument()`
```
Input   : documentId in URL path
Action  : Finds the document, sets isValid = true, saves it
Returns : "Document validated successfully" or 404
```

### `GET /api/documents/uploaded/{appId}` → `viewUploadedDocuments()`
```
Returns : Documents via the @ManyToOne JPA relationship
```

### `POST /api/documents/link` → `linkDocument()`
```
Params  : appId, documentName
Action  : Creates a new Document record with type "SUPPORTING" linked to the application
Returns : "Document linked successfully" or error message
Used by : Documents page — when user types a document name and clicks Link
```

### `GET /api/documents/application/{appId}` → `getDocumentsByApplication()`
```
Returns : Documents via the direct applicationId column
Used by : Documents page — to display linked documents table
```

---

## `controller/ReportingController.java`

**Route prefix:** `/api/reports`

### `GET /api/reports/disbursements` → `getDisbursementReport()`
```
Returns : All Approval records (used as a summary view on the Reports page)
```

### `GET /api/reports/loan-status-stats` → `getStatusStats()`
```
Returns : { "Pending": 5, "Approved": 3, "Rejected": 2 }
Action  : Fetches all loans, groups them by status, counts each group
Used by : Dashboard page — to show the Quick Statistics cards
         Reports page — to show loan status summary
```

---

---

# MODULE 7 — Frontend (Templates & JavaScript)

## How Thymeleaf Works

Thymeleaf is a **server-side template engine**. When your browser requests `/loans`, Spring:
1. Renders `loans.html` on the server
2. Processes all `th:` and `sec:` attributes (these never reach the browser)
3. Sends back plain HTML

**Key attributes:**
| Attribute | Meaning |
|---|---|
| `th:href="@{/css/cblos.css}"` | Adds the app's context path automatically |
| `th:if="${param.error}"` | Only shows this element if `?error` is in the URL |
| `sec:authentication="name"` | Prints the logged-in user's username |
| `sec:authorize="hasRole('MANAGER')"` | Only renders this HTML if user has that role |

---

## Templates Overview

### `login.html`
- Shows a login card with username/password fields
- Form POSTs to `/login` — Spring Security handles it
- `th:if="${param.error}"` shows "Invalid credentials" banner if `?error` in URL
- `th:if="${param.logout}"` shows "Logged out" info banner if `?logout` in URL

### `dashboard.html`
- Displays the logged-in username in the top bar
- **Quick Stats section:** On page load, JS calls `GET /api/loans`, counts how many are Pending/Approved/Rejected, and fills in the three coloured stat cards (green/orange/red)
- **Feature Grid:** 6 clickable navigation cards linking to each module

### `loans.html`
- **View All tab:** Calls `GET /api/loans`, uses `createTable()` to render a table
- **Submit New tab:** Form with Company Name, Loan Type, Amount, Annual Income; on submit calls `POST /api/loans/submit`

### `evaluate.html`
- Dropdown populated from `GET /api/loans`
- "Run Evaluation" button calls `POST /api/credit-evaluations/run/{appId}`
- Shows: Risk Score, Credit Score, DTI Ratio, Recommended Action, Risk Level badge

**Risk level display logic:**
```
riskScore >= 0.85  →  🟢  LOW RISK
riskScore >= 0.75  →  🟡  LOW-MEDIUM
riskScore >= 0.60  →  🟠  MEDIUM
riskScore >= 0.45  →  🔴  HIGH
riskScore  < 0.45  →  🔴  VERY HIGH
```

### `approve.html`
- Application dropdown, Level dropdown (role-filtered via `sec:authorize`), Approve/Reject radio, Comments
- **Role-based dropdown filtering:**
  - Manager sees only "Level 1"
  - Director sees "Level 2" and "Level 3"
  - Admin sees all levels
- On submit: saves `appId` to `submittedAppId` before `form.reset()`, then calls `POST /api/approvals/process`, then calls `loadApprovals(submittedAppId)` to refresh the table
- **Approval History table** shows: Row #, Level, Status badge, Comments, Date
- Header shows: "Application ID: X | Company: Y" using the `appMap` object

### `documents.html`
- "Link Document" form calls `POST /api/documents/link`
- Document list table from `GET /api/documents/application/{appId}`

### `disburse.html`
- Form for initiating disbursement (Application, Amount, Tenure, Rate)
- Track section shows disbursement history

### `reports.html`
- Loan status counts from `GET /api/reports/loan-status-stats`
- Disbursements summary from `GET /api/reports/disbursements`

---

## `static/js/api.js`

Central file that contains all API call functions. Every function uses the `apiCall()` wrapper.

### `apiCall(method, endpoint, data)`
```
Purpose : Generic HTTP fetch wrapper
Input   : HTTP method, URL endpoint (relative), optional data object
Action  : Builds request with Content-Type: application/json header
          Throws Error if response status is not 2xx
Returns : Parsed JSON response
```

### `LoanAPI`
| Method | Endpoint Called | Purpose |
|---|---|---|
| `LoanAPI.getAll()` | `GET /api/loans` | Get all loan applications |
| `LoanAPI.submit(data)` | `POST /api/loans/submit` | Submit a new application |

### `CreditEvalAPI`
| Method | Endpoint Called | Purpose |
|---|---|---|
| `CreditEvalAPI.run(appId)` | `POST /api/credit-evaluations/run/{appId}` | Trigger evaluation |
| `CreditEvalAPI.getLatest(appId)` | `GET /api/credit-evaluations/{appId}/latest` | Get latest result |

### `ApprovalAPI`
| Method | Endpoint Called | Purpose |
|---|---|---|
| `ApprovalAPI.process(appId, level, approved, comments)` | `POST /api/approvals/process` | Submit approval decision |
| `ApprovalAPI.getByApplication(appId)` | `GET /api/approvals/status/{appId}` | Get approval history |
| `ApprovalAPI.isLevel2Required(appId)` | `GET /api/approvals/needs-level2/{appId}` | Check if L2 is needed |

### `DocumentAPI`
| Method | Endpoint Called | Purpose |
|---|---|---|
| `DocumentAPI.link(appId, name)` | `POST /api/documents/link` | Link document to loan |
| `DocumentAPI.getByApplication(appId)` | `GET /api/documents/application/{appId}` | Get document list |

### `DisbursementAPI`
| Method | Endpoint Called | Purpose |
|---|---|---|
| `DisbursementAPI.initiate(data)` | `POST /api/disbursements/initiate` | Create disbursement |
| `DisbursementAPI.getByApplication(appId)` | `GET /api/disbursements/track/{appId}` | Get disbursement list |

### `ReportsAPI`
| Method | Endpoint Called | Purpose |
|---|---|---|
| `ReportsAPI.getDisbursementReport()` | `GET /api/reports/disbursements` | Get report data |
| `ReportsAPI.getLoanStatusStats()` | `GET /api/reports/loan-status-stats` | Get status counts |

---

## `static/js/utils.js`

UI helper functions that are shared across all pages. These functions do NOT call APIs — they just manipulate the HTML.

| Function | What it does |
|---|---|
| `showLoading(containerId)` | Sets an element's content to "Loading..." while waiting for an API call |
| `showError(containerId, message)` | Shows a red error alert inside a container element |
| `showSuccess(message)` | Shows a green pop-up toast in the top-right corner. Disappears automatically after 3 seconds. |
| `formatDate(dateString)` | Converts `"2026-03-08"` to `"Mar 8, 2026"`. Returns "N/A" if input is null. |
| `formatCurrency(amount)` | Formats `50000` to `"$50,000.00"` using US dollar format |
| `formatPercent(value)` | Converts `0.75` to `"75.00%"` |
| `getStatusBadge(status)` | Returns a coloured HTML `<span>` badge for Pending (orange), Approved (green), or Rejected (red) |
| `createTable(data, columns)` | Generates a full HTML `<table>` from an array of objects. Accepts column definitions that include an optional `format` function (e.g. `formatCurrency`). |
| `clearForm(formId)` | Resets all form fields to empty |
| `getFormData(formId)` | Reads all form fields and returns them as a plain JavaScript object `{ fieldName: value, ... }` |
| `disableButton(buttonId, loading)` | Disables a button and changes its text to "Loading..." to prevent double-clicks |
| `enableButton(buttonId, text)` | Re-enables a button and restores its original label |
| `createCard(title, content, footer)` | Builds an HTML card `<div>` string |
| `createFormField(name, label, type, required, placeholder)` | Generates a labelled `<input>` field HTML string |
| `highlightJson(json)` | Pretty-prints a JSON object inside a `<pre>` block |
| `getUrlParam(paramName)` | Reads a query string value from the URL, e.g. `getUrlParam("id")` reads `?id=5` |
| `goToPage(page, params)` | Redirects the browser to a different page with optional query parameters |

---

## `static/css/cblos.css`

Global stylesheet. CSS custom properties (variables) are defined at the top so colours can be changed in one place:

| Variable | Value | Where used |
|---|---|---|
| `--brand-primary` | `#0f6fff` (blue) | Top bar, buttons, links, badges |
| `--brand-primary-700` | `#0b52bf` (darker blue) | Logo text |
| `--brand-accent` | `#00b894` (green) | Primary action buttons |
| `--brand-bg` | `#f5f7fb` (light grey) | Page background |
| `--text` | `#101828` (near black) | Body text |
| `--muted` | `#667085` (grey) | Labels, secondary text |
| `--error` | `#d92027` (red) | Error banners |

**Notable CSS classes:**

| Class | What it styles |
|---|---|
| `.topbar` | The blue navigation bar at the top of every page |
| `.container` | Centred content area (max 960px wide) |
| `.btn-back` | Small outlined blue back-to-dashboard button on all module pages. Transparent background, blue border, fills on hover. |
| `.btn-primary` | Green action button (brand-accent colour) |
| `.stat-card.approved` | Green background for Approved count |
| `.stat-card.pending` | Orange background for Pending count |
| `.stat-card.rejected` | Red background for Rejected count |
| `.auth-body / .auth-card` | Full-screen centred card layout for the login page |

---

---

# MODULE 8 — Test Classes

## `CblosApplicationTests.java`
Basic Spring context load test. Confirms the application context starts up without errors.

```java
@SpringBootTest
class CblosApplicationTests {
    @Test
    void contextLoads() { }   // passes if Spring starts without exception
}
```

## `service/CreditEvaluationServiceTest.java`
Unit tests for the risk scoring logic. Uses Mockito to avoid needing a real database.

| Test method | What it verifies |
|---|---|
| Tests for `calculateInternalRiskScore()` | Checks credit score → risk % mapping is correct |
| Tests for `computeRiskScore()` | Verifies penalty deductions produce expected final scores |

---

---

# Summary: Key Design Decisions

| Decision | Reasoning |
|---|---|
| **In-memory users** instead of DB users | Simple setup for a demo/internal app. Roles are fixed and well-known. |
| **Thymeleaf + Vanilla JS** instead of React | No separate frontend build step needed; everything in one Spring project. |
| **JPA ddl-auto=update** | Tables auto-create/update on startup — no manual SQL scripts needed for development. |
| **`PhysicalNamingStrategyStandardImpl`** | Column names match Java field names exactly (e.g. `applicationId` not `application_id`). |
| **Mock credit bureau** | Avoids external API dependency. Uses company name hash to be deterministic (same input = same score). |
| **Repayment schedule as JSON TEXT** | The schedule has variable length (depends on tenure). Storing as JSON in a TEXT column is simpler than a separate `ScheduleRow` table. |
| **Port 8082** | Avoids conflict with other common services that run on 8080. |
| **Role check in both frontend AND backend** | Frontend filters dropdown options for better UX. Backend enforces the 403 rule so the restriction cannot be bypassed by API calls. |

---

*CBLOS Project Explanation Guide — v0.0.1-SNAPSHOT | March 8, 2026*
