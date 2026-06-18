# Credit Evaluation Module
## CBLOS — Corporate Banking Loan Origination System

> **Module Purpose:** Automatically analyse a loan application and determine how risky it is to lend money to the company.

---

## Table of Contents

1. [What This Module Does](#1-what-this-module-does)
2. [Files Involved](#2-files-involved)
3. [Database Table — CreditEvaluation](#3-database-table--creditevaluation)
4. [Repository — CreditEvaluationRepository](#4-repository--creditevaluationrepository)
5. [Service — CreditEvaluationService](#5-service--creditevaluationservice)
6. [Controller — CreditEvaluationController](#6-controller--creditevaluationcontroller)
7. [UI Page — evaluate.html](#7-ui-page--evaluatehtml)
8. [Risk Scoring Formula](#8-risk-scoring-formula)
9. [How This Module Connects to Approval](#9-how-this-module-connects-to-approval)
10. [End-to-End Flow Diagram](#10-end-to-end-flow-diagram)

---

## 1. What This Module Does

When a company applies for a loan, a bank officer must decide: **"Is it safe to lend money to this company?"**

The Credit Evaluation module answers this question automatically by:

1. Fetching a **credit bureau score** for the company (mocked in this system)
2. Calculating a **risk score** from 0.0 to 1.0 based on multiple financial factors
3. Computing the **Debt-to-Income (DTI) ratio** — how much debt vs income
4. Assigning a **grade** (A through E)
5. Producing a **recommended action** — e.g., approve at Manager level, require Director, or decline
6. Saving all results to the database and displaying them on screen

The recommendation from this module directly **controls how many approval levels** are required before the loan can be disbursed.

---

## 2. Files Involved

```
src/main/java/com/banking/cblos/
│
├── model/
│   └── CreditEvaluation.java               ← Database table (entity)
│
├── repository/
│   └── CreditEvaluationRepository.java     ← Database query methods
│
├── service/
│   └── CreditEvaluationService.java        ← All scoring logic (core of module)
│
└── controller/
    └── CreditEvaluationController.java     ← HTTP API endpoints

src/main/resources/templates/
└── evaluate.html                           ← The UI page shown to users

src/main/resources/static/js/
└── api.js                                  ← CreditEvalAPI (frontend API calls)
```

---

## 3. Database Table — `CreditEvaluation.java`

**Package:** `com.banking.cblos.model`
**Annotations:** `@Entity`, `@Table(name = "CreditEvaluation")`

Every time "Run Evaluation" is clicked, one new row is inserted into this table.

### Table Columns

| Column | Java Type | Description |
|---|---|---|
| `evaluationId` | `Integer` | Auto-generated primary key (unique row ID) |
| `applicationId` | `Integer` | Foreign key — links to the `LoanApplication` table |
| `creditScore` | `Integer` | Bureau score fetched for this company (620–820 in mock) |
| `riskScore` | `BigDecimal` | Creditworthiness score — **0.0 to 1.0, higher = safer borrower** |
| `debtToIncomeRatio` | `BigDecimal` | Loan amount ÷ Annual income |
| `recommendedAction` | `String` | System's recommendation (e.g., `"Approve-L1"`, `"Decline"`) |
| `evaluationDate` | `LocalDate` | Date the evaluation was run (set automatically) |

### Important Points

- A single loan application can be evaluated **multiple times**. Each run creates a new row.
- The **most recent row** is always the one used for decisions.
- `evaluationId` is also exposed as `"id"` in the JSON response (`@JsonProperty("id")`) for the frontend to read.

### Critical Bug That Was Fixed

`debtToIncomeRatio` and `recommendedAction` originally had the `@Transient` annotation. In JPA, `@Transient` means **"do not save this field to the database"**. So even though the service computed these values, they were never actually stored.

This caused `ApprovalService.isLevel2Required()` to always read `null` from the database and default to `true` — meaning **every loan required Director approval**, even Grade A loans. Removing `@Transient` fixed the entire approval flow.
c
---

## 4. Repository — `CreditEvaluationRepository.java`

**Package:** `com.banking.cblos.repository`
**Extends:** `JpaRepository<CreditEvaluation, Integer>`

Inherits standard CRUD methods (`save`, `findById`, `findAll`, `deleteById`) automatically.

### Custom Method

```java
CreditEvaluation findFirstByApplicationIdOrderByEvaluationDateDesc(Integer appId);
```

**What it does:** Fetches the single most recent evaluation for a given application ID.

**SQL it generates:**
```sql
SELECT * FROM CreditEvaluation
WHERE applicationId = ?
ORDER BY evaluationDate DESC
LIMIT 1
```

**Used by:**
- `CreditEvaluationController.getLatestEvaluation()` — to return results to the UI
- `CreditEvaluationController.getRiskScore()` — to return just the score
- `ApprovalService.isLevel2Required()` — to read the recommendation before allowing L2 approval

---

## 5. Service — `CreditEvaluationService.java`

**Package:** `com.banking.cblos.service`
**Annotation:** `@Service`

This is the **core of the module** — all business logic lives here.

---

### Method 1: `evaluateCredit(LoanApplication app)` — PUBLIC

```
Input   : A LoanApplication entity object
Returns : CreditEvaluation (saved to the database)
```

This is the **main orchestrator method** called by the controller. It calls all private helpers in sequence:

```
Step 1 → fetchExternalCreditScore(companyName)     get bureau score (620–820)
Step 2 → computeRiskScore(app, bureauScore)         compute 0.0–1.0 score
Step 3 → computeDebtToIncome(app)                   compute loanAmount ÷ annualIncome
Step 4 → gradeFromScore(riskScore)                  convert score to grade A/B/C/D/E
Step 5 → recommendationFromGrade(grade)             convert grade to action string
Step 6 → build CreditEvaluation object, set today's date
Step 7 → save to DB via evalRepo.save(eval)
Step 8 → return the saved object
```

The `@Transactional` annotation ensures that if any step fails, the database is not left in a partial state.

---

### Method 2: `fetchExternalCreditScore(String companyName)` — PRIVATE

```
Input   : Company name string
Returns : Integer between 620 and 820
```

In a real bank this would call an external credit bureau (CIBIL, Experian, etc.) over an API. In this system it is **mocked** using the company name's hash code:

```java
int base = Math.abs(companyName.hashCode());
return 620 + (base % 201);
```

**Why hash-based?** It is **deterministic** — the same company name always returns the same score. This makes testing consistent: "ABC Corp" will always get the same bureau score every time you evaluate it.

**Score range:** 620 to 820
- This range is deliberately kept in the "average to good" band
- Scores below 600 are never returned by the mock, so the bureau penalty is always **−0.10** (never −0.30)

---

### Method 3: `computeRiskScore(LoanApplication app, int bureauScore)` — PRIVATE

```
Input   : The loan application and the bureau score
Returns : double between 0.0 and 1.0
          Higher score = better creditworthiness = safer to lend
```

**Algorithm — starts at 1.0 (perfect) and deducts penalties:**

| Risk Factor | Condition | Deduction |
|---|---|---|
| Bureau Score | Less than 600 (bad credit history) | **−0.30** |
| Bureau Score | 600 to 699 (average credit history) | **−0.10** |
| Bureau Score | 700 or above (good credit history) | **0.00** |
| Annual Income | Less than $50,000 | **−0.20** |
| Loan Amount | Greater than $100,000 | **−0.10** |

After all deductions, the score is:
- **Clamped** — never goes below 0.0 or above 1.0
- **Rounded** to 2 decimal places

**Example Calculations:**

| Scenario | Bureau | Income | Loan Amt | Calculation | Final Score |
|---|---|---|---|---|---|
| Low Risk | 750 | $80,000 | $60,000 | 1.0 − 0 − 0 − 0 | **1.00** |
| Moderate | 680 | $80,000 | $60,000 | 1.0 − 0.10 − 0 − 0 | **0.90** |
| Higher Risk | 680 | $40,000 | $120,000 | 1.0 − 0.10 − 0.20 − 0.10 | **0.60** |
| High Risk | 650 | $30,000 | $150,000 | 1.0 − 0.10 − 0.20 − 0.10 | **0.60** |

---

### Method 4: `computeDebtToIncome(LoanApplication app)` — PRIVATE

```
Input   : Loan application (reads loanAmount and annualIncome)
Returns : BigDecimal (rounded to 2 decimal places)
Formula : loanAmount ÷ annualIncome
```

**What it means:**
- DTI = 0.75 means the loan is 75% of the company's annual income
- **Lower DTI = less risky** — the company is not over-borrowing relative to their income
- Returns `0` if income is null or zero (safe default, avoids divide-by-zero crash)

**Example:** Loan $60,000 ÷ Income $80,000 = **DTI 0.75 (75%)**

---

### Method 5: `gradeFromScore(double score)` — PRIVATE

```
Input   : Risk score (0.0 to 1.0)
Returns : Grade letter — "A", "B", "C", "D", or "E"
```

| Score Range | Grade | Risk Level | Meaning |
|---|---|---|---|
| 0.85 and above | **A** | 🟢 LOW | Excellent creditworthiness |
| 0.75 to 0.84 | **B** | 🟡 LOW-MEDIUM | Good, minor concerns |
| 0.60 to 0.74 | **C** | 🟠 MEDIUM | Fair, needs attention |
| 0.45 to 0.59 | **D** | 🔴 HIGH | Poor, high risk |
| Below 0.45 | **E** | 🔴 VERY HIGH | Very poor, near-certain default risk |

---

### Method 6: `recommendationFromGrade(String grade)` — PRIVATE

```
Input   : Grade letter ("A" through "E")
Returns : Recommendation string
```

| Grade | Recommended Action | What It Means in the Workflow |
|---|---|---|
| A | `Approve-L1` | Manager alone can approve. Director not required. |
| B | `Approve-L2` | Manager approves first, then Director must also approve. |
| C | `Manual-Review` | System cannot decide — human review required outside the app. |
| D | `Manual-Review-Enhanced` | Intensive human review with additional checks required. |
| E | `Decline` | System recommends rejection of this loan. |

> This string (`recommendedAction`) is saved to the database and later read by `ApprovalService.isLevel2Required()` to decide whether a Director approval step is mandatory.

---

### Method 7: `getLatest(Integer appId)` — PUBLIC

```
Input   : Application ID
Returns : The most recent CreditEvaluation for that application, or null if none exists
```

A simple pass-through to the repository:
```java
return evalRepo.findFirstByApplicationIdOrderByEvaluationDateDesc(appId);
```

---

### Method 8: `calculateInternalRiskScore(Integer creditScore)` — PUBLIC

```
Input   : A credit score (300–850)
Returns : A risk percentage (0–100), where HIGHER means MORE risky
```

This is an **inverted** scale — the opposite of `riskScore`. Used in unit tests:

```
Credit score 850  →  0%  risk (perfect)
Credit score 300  →  100% risk (terrible)
Formula: risk = (850 − creditScore) / 550 × 100
```

> Not used in the main UI flow. Present for test coverage purposes.

---

## 6. Controller — `CreditEvaluationController.java`

**Package:** `com.banking.cblos.controller`
**Annotations:** `@RestController`, `@RequestMapping("/api/credit-evaluations")`

All responses are JSON. All endpoints require a valid login session.

---

### Endpoint 1: `POST /api/credit-evaluations/run/{appId}`

```
Method  : runEvaluation(@PathVariable Integer appId)
Input   : appId in the URL path
Action  : Looks up the LoanApplication by ID
          If found → calls evalService.evaluateCredit(app)
          If not found → returns HTTP 404
Returns : Full CreditEvaluation JSON object
```

**Called by:** The "Run Evaluation" button on `evaluate.html`

**Sample response:**
```json
{
  "id": 3,
  "evaluationId": 3,
  "applicationId": 7,
  "creditScore": 742,
  "riskScore": 0.90,
  "debtToIncomeRatio": 0.75,
  "recommendedAction": "Approve-L1",
  "evaluationDate": "2026-03-09"
}
```

---

### Endpoint 2: `GET /api/credit-evaluations/{appId}/latest`

```
Method  : getLatestEvaluation(@PathVariable Integer appId)
Input   : appId in the URL path
Returns : The most recent CreditEvaluation JSON, or HTTP 404 if none found
```

**Called by:** When the evaluate page needs to display a previously run result.

---

### Endpoint 3: `GET /api/credit-evaluations/risk-score/{appId}`

```
Method  : getRiskScore(@PathVariable Integer appId)
Input   : appId in the URL path
Returns : Just the riskScore number (e.g. 0.90), or HTTP 404
```

**Called by:** When only the numeric score is needed without the full evaluation object.

---

## 7. UI Page — `evaluate.html`

**Route:** `GET /evaluate` (served by `PageController`)

---

### On Page Load — `loadApplications()`

```
Action  : Calls GET /api/loans
          Fills the dropdown with all loan applications
Format  : "7 - ABC Corp ($60000)"
```

---

### On Button Click — `runEvaluation()`

```
Step 1  : Reads the selected appId from the dropdown
Step 2  : Shows "Loading..." in the message area
Step 3  : Calls CreditEvalAPI.run(appId)  →  POST /api/credit-evaluations/run/{appId}
Step 4  : Receives the result JSON
Step 5  : Calculates the risk level label based on riskScore
Step 6  : Renders 3 score cards + a details table
```

**Risk level labels assigned in the UI:**

```javascript
riskScore >= 0.85  →  "LOW"        colour: green   (#4caf50)
riskScore >= 0.75  →  "LOW-MEDIUM" colour: yellow-green (#8bc34a)
riskScore >= 0.60  →  "MEDIUM"     colour: orange  (#ff9800)
riskScore >= 0.45  →  "HIGH"       colour: red     (#d92027)
riskScore  < 0.45  →  "VERY HIGH"  colour: red     (#d92027)
```

---

### What Is Displayed on Screen

**Card 1 — Risk Score**
- Shows `riskScore × 100` as a percentage (e.g. `90.0%`)
- Colour matches the risk level (green / orange / red)
- Shows a coloured badge: "LOW RISK" / "MEDIUM RISK" etc.

**Card 2 — Debt-to-Income Ratio**
- Shows `debtToIncomeRatio × 100` as a percentage (e.g. `75.0%`)
- Note: "Lower is better"

**Card 3 — Recommendation**
- Shows the `recommendedAction` string (e.g. `Approve-L1`)

**Details Table**
- Evaluation ID, Application ID, Risk Score %, DTI Ratio %, Evaluated Date

---

## 8. Risk Scoring Formula

### Summary

$$\text{Risk Score} = 1.0 - \text{Bureau Penalty} - \text{Income Penalty} - \text{Amount Penalty}$$

### Penalty Table

| Factor | Condition | Penalty Applied |
|---|---|---|
| Credit bureau score | < 600 | −0.30 |
| Credit bureau score | 600–699 | −0.10 |
| Credit bureau score | ≥ 700 | −0.00 |
| Annual income | < $50,000 | −0.20 |
| Loan amount requested | > $100,000 | −0.10 |

### Grade & Recommendation Table

| Risk Score | Grade | Risk Label | Recommended Action | Levels Required |
|---|---|---|---|---|
| ≥ 0.85 | A | 🟢 LOW | `Approve-L1` | Manager only |
| ≥ 0.75 | B | 🟡 LOW-MEDIUM | `Approve-L2` | Manager + Director |
| ≥ 0.60 | C | 🟠 MEDIUM | `Manual-Review` | Human review |
| ≥ 0.45 | D | 🔴 HIGH | `Manual-Review-Enhanced` | Enhanced review |
| < 0.45 | E | 🔴 VERY HIGH | `Decline` | Reject |

### Worked Examples

**Example 1 — Grade A (Low Risk)**
```
Company     : "Global Tech Ltd"
Bureau Score: 750     → No penalty (≥700)
Annual Income: $90,000 → No penalty (≥$50,000)
Loan Amount : $80,000  → No penalty (≤$100,000)

Risk Score  = 1.0 − 0.0 − 0.0 − 0.0 = 1.00
Grade       = A
Action      = Approve-L1   (Manager can approve alone)
```

**Example 2 — Grade B (Low-Medium Risk)**
```
Company     : "StartupXYZ"
Bureau Score: 680     → Penalty −0.10 (600–699)
Annual Income: $75,000 → No penalty
Loan Amount : $80,000  → No penalty

Risk Score  = 1.0 − 0.10 = 0.90
Grade       = A  →  still Grade A (>= 0.85)
Action      = Approve-L1
```

**Example 3 — Grade C (Medium Risk)**
```
Company     : "SmallBiz Co"
Bureau Score: 650     → Penalty −0.10
Annual Income: $40,000 → Penalty −0.20  (< $50,000)
Loan Amount : $120,000 → Penalty −0.10  (> $100,000)

Risk Score  = 1.0 − 0.10 − 0.20 − 0.10 = 0.60
Grade       = C
Action      = Manual-Review
```

---

## 9. How This Module Connects to Approval

The Credit Evaluation module is the **gateway** to the approval workflow.

```
Credit Evaluation runs
         │
         │  saves recommendedAction to DB
         ▼
ApprovalService.isLevel2Required(appId)
         │
         │  reads recommendedAction from DB
         │
         ├─── "Approve-L1"   →  returns FALSE  →  Manager alone is enough
         │
         └─── anything else  →  returns TRUE   →  Director MUST also approve
```

**What happens if no evaluation has been run?**
`isLevel2Required()` finds `null` (no record in DB) and defaults to `true` — Director approval is always required as a safe fallback.

**Approval level decision summary:**

| recommendedAction | Manager (L1) | Director (L2) | Final Result |
|---|---|---|---|
| `Approve-L1` | ✅ Approves | ❌ Not needed | Loan **Approved** |
| `Approve-L2` | ✅ Approves first | ✅ Must also approve | Loan **Approved** |
| `Manual-Review` | Can approve L1 | Must approve L2 | Pending human review |
| `Decline` | Can reject | — | Loan **Rejected** |

---

## 10. End-to-End Flow Diagram

```
 USER CLICKS "RUN EVALUATION" ON evaluate.html
              │
              ▼
 evaluate.html JS — runEvaluation()
    └─ calls CreditEvalAPI.run(appId)
              │
              ▼  POST /api/credit-evaluations/run/{appId}
 CreditEvaluationController.runEvaluation()
    └─ looks up LoanApplication from DB
    └─ calls evalService.evaluateCredit(app)
              │
              ▼
 CreditEvaluationService.evaluateCredit(app)
    │
    ├─ fetchExternalCreditScore("Company Name")
    │     └─ hash-based mock → returns 620–820
    │
    ├─ computeRiskScore(app, bureauScore)
    │     └─ starts 1.0, applies deductions → returns 0.0–1.0
    │
    ├─ computeDebtToIncome(app)
    │     └─ loanAmount ÷ annualIncome → DTI ratio
    │
    ├─ gradeFromScore(riskScore)
    │     └─ 0.85=A, 0.75=B, 0.60=C, 0.45=D, else E
    │
    ├─ recommendationFromGrade(grade)
    │     └─ A="Approve-L1", B="Approve-L2", C/D="Manual-Review", E="Decline"
    │
    └─ builds CreditEvaluation, saves to DB, returns it
              │
              ▼
 Controller returns CreditEvaluation as JSON
              │
              ▼
 evaluate.html JS receives JSON result
    └─ calculates risk label (LOW / MEDIUM / HIGH / VERY HIGH)
    └─ renders 3 score cards + details table
              │
              ▼
 SCREEN SHOWS: Risk Score %, DTI Ratio %, Recommendation, Risk Badge
              │
              │
              ▼ (later, when approving)
 ApprovalService.isLevel2Required(appId)
    └─ reads recommendedAction from DB
    └─ "Approve-L1" → Manager only
    └─ anything else → Director required
```

---

*Credit Evaluation Module Documentation — CBLOS v0.0.1-SNAPSHOT | March 9, 2026*
