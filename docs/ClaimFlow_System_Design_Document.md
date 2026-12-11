# ClaimFlow – Claims Management System (Release 1.0)
## System Design Document (SDD) — Version 0.3
### Draft for Technical Review

**Client:** Sahyadri General Insurance Company Limited, Pune  
**Prepared for:** LogicVeda Technologies – ClaimFlow Project Team and Technical Reviewers  
**Release scope:** Motor Own-Damage Claims – Private Cars and Two-Wheelers  
**Document version:** 0.3  
**Date:** 11 December 2026  
**Status:** Draft – Pending Technical Review and Approval

> **Document status:** This is a proposed system design, not an approved implementation specification. Business rules marked as open or provisional must not be treated as confirmed requirements until the designated stakeholder provides written confirmation.

---

## 1. Document Information

| Field | Details |
|---|---|
| Project Name | ClaimFlow – Claims Management System |
| Project Code | ClaimFlow |
| Client | Sahyadri General Insurance Company Limited, Pune |
| Release | Release 1.0 – Motor Own-Damage Claims |
| Document Version | 0.3 |
| Prepared For | LogicVeda Technologies – ClaimFlow Project Team and Technical Reviewers |
| Prepared By | Project Team / Technical Design Contributor |
| Status | Draft – Pending Technical Review and Approval |
| Date | 11 December 2026 |
| Authoritative inputs | BRD `LV/DEL/BRD/2026-131`, Version 1.0, dated 24 November 2026; `SGI_document_formats.pdf`; `SGI_MOTOR_POLICIES_18NOV.csv` |

### 1.1 Revision History

| Version | Date | Description | Status |
|---|---|---|---|
| 0.1 | 11 Dec 2026 | Initial system design draft. | Superseded |
| 0.2 | 11 Dec 2026 | Added outbox pattern, tenant integrity, import quarantine, authority model, lifecycle questions and durable storage. | Superseded |
| 0.3 | 11 Dec 2026 | Clarified registration idempotency, import-worker recovery, monetary precision, lifecycle ambiguity, provisional requirements, database relationships and verification status of CSV statistics. | Draft – Pending Review |

### 1.2 Documentation Conventions

- **[BRD Confirmed]** – Explicitly stated in the approved BRD or client-supplied document formats.
- **[Proposed Design]** – Engineering design proposed for technical review.
- **[Assumption – Needs Approval]** – Temporary working assumption that requires team or client approval.
- **[Open Client Question]** – Business ambiguity requiring written confirmation from the client contact or designated stakeholder.
- **[Planned]** – Intended implementation or test; not yet implemented or executed.
- **[Not Verified]** – A source-data observation that must be reproduced against the supplied source file before it is treated as a confirmed statistic.

**Privacy requirement [BRD Confirmed – Annexure A.4]:** Real customer names, mobile numbers, individual policy numbers and identity numbers must not appear in this document, application logs, test fixtures committed to Git, screenshots, or demo artifacts. Use synthetic data in development and demonstrations.

---

## 2. Executive Summary

**[BRD Confirmed]** Sahyadri General Insurance Company Limited currently processes motor own-damage claims through a legacy module and supplementary spreadsheet-based surveyor assessments. The BRD identifies control weaknesses involving IDV limits, inconsistent depreciation, claim-number sequence gaps and incomplete auditability. It also describes operational issues with surveyor workload distribution and differences between initial assessments and final garage bills.

**[Proposed Design]** ClaimFlow Release 1.0 is a multi-company web application using a Spring Boot modular monolith and a React TypeScript frontend. The proposed platform provides read-only policy data, OD claim registration, controlled claim lifecycle transitions, surveyor assignment, server-side assessment calculations, approval controls, document storage, audit history and background CSV imports.

The proposed architecture uses Java 21, Spring Boot 3, Spring Security, Spring Data JPA, PostgreSQL, Flyway, Redis, RabbitMQ, React 18 and TypeScript. It uses database transactions for claim creation and numbering, a transactional outbox for import-job publication, durable private object storage for files, and company-scoped access controls.

This document distinguishes confirmed BRD requirements from technical proposals and unresolved business decisions. It is not an authorization to implement unresolved business rules as if they were approved.

---

## 3. Project Scope

### 3.1 Included Functionality

**[BRD Confirmed]**

- Multi-company foundation with companies, branches, users and the six BRD-defined roles.
- Read-only policy repository with search by policy number, vehicle registration number and mobile number.
- Background policy CSV import with row-level outcomes.
- OD claim registration for eligible private cars and two-wheelers.
- Backend-enforced claim lifecycle and claim history.
- Reopening of closed claims within 30 days with a reason (**R13 – Should Have**).
- Branch-based surveyor assignment and reassignment, retaining earlier notes and photographs (**R20 – Should Have**).
- Document and photograph uploads, with a 10 MB per-file limit and content validation.
- Required-document checks before a claim can progress beyond the Assessed stage.
- Part-wise assessment and server-side depreciation/excess calculation.
- Zero-depreciation add-on handling, subject to the unresolved two-claims-per-year counting rule.
- Approval limits and prevention of self-approval.
- Append-only claim audit history.
- A4 Survey Assessment Sheet and Claim Approval Note based on the client-supplied formats.

### 3.2 Excluded Functionality

| Excluded item | BRD position | Proposed system behaviour |
|---|---|---|
| Third-party injury/death claims | Outside Release 1.0 scope. | Block registration of TP claims. |
| Theft and total-loss claims | Outside the stated OD repair workflow. | Do not create a separate theft/total-loss workflow. Apply the BRD's 75% IDV stop rule once its calculation basis is confirmed. |
| Payment disbursement | Payment is performed in the client's external finance system. | Store claim approval and payable information; do not initiate payment. |
| Premiums, renewals and NCB at renewal | Remain in the client's master policy system. | Policy records are read-only in ClaimFlow. |

### 3.3 External Dependencies

- Client policy source file `SGI_MOTOR_POLICIES_18NOV.csv`.
- Client-supplied surveyor and network-garage master lists.
- `SGI_document_formats.pdf` for print-document layout.
- Written resolution of BRD Open Points 1–6 and the additional questions in Section 21.
- Confirmation of deployment credentials, storage provider, broker provider and environment configuration.

---

## 4. Functional Requirements Traceability

**[BRD Confirmed]** The table summarizes R1–R29. Priority labels must match the BRD: M = Must Have, S = Should Have, C = Could Have.

| Area | BRD ID | Requirement summary | Priority | SDD section |
|---|---|---|---|---|
| Company/Branch | R1 | Multi-company data with company-specific branches and users. | M | 6, 8, 17 |
| Users/Roles | R2 | Users have a role and branch association. | M | 6, 7, 8 |
| Audit | R3 | Changes identify actor, time and branch. | M | 8, 17 |
| Policy | R4 | Policy contains insured, vehicle, IDV, cover, dates, branch and add-ons. | M | 8, 11 |
| Policy | R5 | Search by policy number, registration number or mobile number. | M | 11, 18 |
| Policy | R6 | TP-only policies are ineligible for OD claims. | M | 11 |
| Policy | R7 | Policy records are read-only in ClaimFlow. | M | 11, 18 |
| Registration | R8 | Reject claim if policy is not in force on date of loss. | M | 11 |
| Numbering | R9 | Branch/FY claim numbers have no committed gaps or duplicates under concurrency. | M | 9 |
| Registration | R10 | Claim vehicle registration must match policy vehicle registration. | M | 11 |
| Lifecycle | R11 | Enforce the defined lifecycle stages and order. | M | 10 |
| Lifecycle | R12 | Backend rejects invalid transitions. | M | 10, 17 |
| Lifecycle | R13 | Reopen closed claim within 30 days with reason. | S | 10 |
| Audit | R14 | Stage history records actor and time. | M | 8, 10, 17 |
| Documents | R15 | Attach photos, bills and PDFs; maximum 10 MB per file. | M | 16 |
| Documents | R16 | Required documents must exist before moving beyond Assessed. | M | 10, 16 |
| Documents | R17 | Validate actual file content, not only filename/extension. | M | 16 |
| Surveyor | R18 | Assign branch surveyor; propose lowest open-claim workload. | M | 13 |
| Surveyor | R19 | Surveyor sees only assigned claims. | M | 7, 13, 17 |
| Surveyor | R20 | Reassignment retains earlier surveyor notes and photos. | S | 13 |
| Assessment | R21 | Part-wise assessment separates material, claimed amount, labour and painting. | M | 14 |
| Assessment | R22 | Apply depreciation by material and vehicle age; do not depreciate labour. | M | 14 |
| Assessment | R23 | Deduct compulsory and voluntary excess once. | M | 14 |
| Assessment | R24 | Stop and flag when payable exceeds IDV or repair exceeds 75% of IDV. | M | 14 |
| Assessment | R25 | Zero-dep add-on support, subject to two-claims-per-year limit. | M | 14 |
| Approval | R26 | Officer ≤ ₹50,000; Manager ≤ ₹2,00,000; Head of Motor Claims > ₹2,00,000; no self-approval. | M | 7, 15 |
| CSV Import | R27 | Load supplied policy CSV through a background process. | M | 12 |
| CSV Import | R28 | Report loaded, corrected and left-out rows with reasons. | M | 12 |
| CSV Import | R29 | Re-importing the same file must not change data. | M | 12 |

**Printed documents:** BRD Section 9 requires the A4 Motor Survey Assessment Sheet and Claim Approval Note. Their final field mapping and visual layout must be checked against `SGI_document_formats.pdf` before acceptance.

---

## 5. High-Level System Architecture

### 5.1 Architecture Style

**[Proposed Design]** Use a modular monolith backend with a React 18 TypeScript single-page application. This avoids the operational overhead of multiple independently deployed services during Release 1.0 while preserving module boundaries.

Suggested backend modules:

- `iam` – authentication, users, roles and permissions
- `organisation` – companies, branches and user-branch mappings
- `policy` – policy search and read-only policy master
- `claim` – registration, numbering and lifecycle
- `surveyor` – assignment and reassignment
- `assessment` – calculation engine and assessment records
- `approval` – approval authority and decisions
- `document` – attachment metadata and private file access
- `import` – CSV jobs, parsing, normalization and row reports
- `audit` – append-only claim history

### 5.2 Technology Stack

| Layer | Technology | Proposed responsibility |
|---|---|---|
| Frontend | React 18 + TypeScript | Role-aware UI and API integration. |
| Backend | Java 21 + Spring Boot 3 | REST APIs and domain services. |
| Security | Spring Security | Authentication, RBAC and scoped authorization. |
| Persistence | Spring Data JPA / Hibernate | Relational persistence. |
| Database | PostgreSQL | Transactional data and constraints. |
| Migrations | Flyway | Versioned schema changes. |
| Cache | Redis | Optional cache for reference data and token revocation. |
| Messaging | RabbitMQ | Asynchronous CSV import job notification. |
| File storage | Private S3-compatible object storage | Durable storage for CSV source files and claim attachments. |
| Testing | JUnit 5, Testcontainers | Unit and integration tests. |
| Local development | Docker Compose, MinIO | Local infrastructure parity. |
| CI/CD | GitHub Actions | Build, test and quality gates. |
| Staging | Render or approved hosting | Proposed deployment target; provider suitability must be validated. |

Redis is not the source of truth for authorization, import job status or financial data. PostgreSQL remains authoritative for those records.

### 5.3 Architecture Flow

```mermaid
flowchart TB
  UI["React 18 + TypeScript SPA"]
  SEC["Spring Security"]
  API["REST Controllers"]
  SVC["Domain Services"]
  JPA["Spring Data JPA"]
  PG[("PostgreSQL + Flyway")]
  REDIS[("Redis")]
  OUTBOX["Transactional Outbox Publisher"]
  RMQ[["RabbitMQ + DLQ"]]
  WORKER["CSV Import Worker"]
  OBJ[("Private Object Storage")]

  UI --> SEC --> API --> SVC --> JPA --> PG
  SVC <--> REDIS
  SVC --> OBJ
  PG --> OUTBOX --> RMQ --> WORKER
  WORKER --> OBJ
  WORKER --> JPA
```

---

## 6. Organisation and Multi-Company Isolation

**[BRD Confirmed – R1, R2, R3, Annexure A.2]** The application must support multiple insurance companies, each with its own branches, users and records.

### 6.1 Proposed Isolation Controls

1. **Database integrity:** Tenant-owned tables carry `company_id`. Where a child references a tenant-owned parent, use composite foreign keys such as `(company_id, branch_id)` referencing `(company_id, id)` on the parent.
2. **Service/repository scoping:** Derive `company_id` from the authenticated principal. Never trust a company ID supplied by a request body or query parameter as the authorization boundary.
3. **Branch and role checks:** Enforce branch membership and role permissions in service-layer authorization for every operation.
4. **Not-found semantics:** Cross-company record lookups return `404 Not Found` as required by the design convention. Out-of-branch behaviour must be consistently specified and tested; use `403` or `404` according to the approved security policy.
5. **Automated tests:** Test cross-company access, cross-branch access, native queries, background jobs and file-download routes.

Composite foreign keys prevent invalid cross-company relationships; they do not replace application authorization.

### 6.2 Organisation Relationships

```mermaid
erDiagram
  COMPANY ||--o{ BRANCH : owns
  COMPANY ||--o{ APP_USER : employs
  COMPANY ||--o{ POLICY : holds
  COMPANY ||--o{ CLAIM : processes
  APP_USER ||--o{ USER_BRANCH : mapped
  BRANCH ||--o{ USER_BRANCH : includes
  BRANCH ||--o{ CLAIM : registers
```

---

## 7. User Roles and Permission Model

### 7.1 BRD Roles and Approval Authority

**[BRD Confirmed]** The BRD identifies six roles: Administrator, Claims Manager, Claims Officer, Surveyor, Finance and Viewer.

R26 identifies three approval thresholds:

- Claims Officer: up to and including ₹50,000.
- Claims Manager: above ₹50,000 and up to and including ₹2,00,000.
- Head of Motor Claims: above ₹2,00,000.

**[Proposed Design – Pending Approval]** Do not automatically grant Head of Motor Claims authority to every Administrator. Use an explicit approval-authority assignment, such as `approval_authority_tier`, or introduce a separately approved role/designation. The exact identity and assignment process must be confirmed.

The approval threshold must be evaluated against the client-confirmed monetary basis. The BRD excerpt identifies approval limits but the SDD must not assume whether the threshold is gross claimed amount, admissible amount or final payable amount without confirmation.

### 7.2 Permission Matrix

Legend: **BRD** = explicitly required at a high level; **Proposed** = requires review; **Pending** = business decision unresolved; **Denied** = prohibited by design.

| Capability | Admin | Claims Manager | Claims Officer | Surveyor | Finance | Viewer |
|---|---|---|---|---|---|---|
| Manage company/branches/users | BRD / Proposed details | Denied | Denied | Denied | Denied | Denied |
| Upload policy CSV | Proposed | Denied | Denied | Denied | Denied | Denied |
| View import report | Proposed | Pending | Denied | Denied | Pending | Denied |
| Search/view policies | Proposed | Proposed | Proposed | Pending | Proposed | Proposed |
| Register claim | Pending | Proposed | Proposed | Denied | Denied | Denied |
| Record late-reporting note | Pending | Proposed | Pending | Denied | Denied | Denied |
| Assign/reassign surveyor | Pending | Proposed | Proposed | Denied | Denied | Denied |
| Record inspection/assessment | Denied | Denied | Denied | Assigned claims only | Denied | Denied |
| Upload claim documents | Pending | Proposed | Proposed | Assigned claims only | Pending | Denied |
| Approve up to ₹50,000 | Only if separately authorized | Subject to authority | Subject to authority | Denied | Denied | Denied |
| Approve ₹50,000–₹2,00,000 | Only if separately authorized | Subject to authority | Denied | Denied | Denied | Denied |
| Approve above ₹2,00,000 | Explicit Head of Motor Claims authority only | Denied unless separately authorized | Denied | Denied | Denied | Denied |
| Approve own assessment | Denied | Denied | Denied | Denied | Denied | Denied |
| Mark repaired/settled/closed | Pending | Pending | Pending | Denied | Pending | Denied |
| Reopen closed claim | Pending | Pending | Pending | Denied | Denied | Denied |
| Cancel claim | Pending | Pending | Pending | Denied | Denied | Denied |
| View audit/print documents | Scoped | Scoped | Scoped | Assigned claims only | Pending | Scoped |

The table is a proposed starting point, not a final permission specification. Each endpoint must have an explicit authorization rule before implementation.

---

## 8. Database Design

**[Proposed Design]** Use PostgreSQL with Flyway-managed migrations. Store monetary source values and final payable values with suitable precision. Use `TIMESTAMPTZ` for instants and an explicit business timezone (`Asia/Kolkata`) when applying date-based policy rules.

### 8.1 Core Tables

| Table | Key design and constraints |
|---|---|
| `company` | `id` primary key; unique company code. |
| `branch` | `id`; `UNIQUE(company_id, id)`; FK to company; unique `(company_id, branch_code)`. |
| `role` | Global role lookup with unique role code, if roles are global across tenants. |
| `app_user` | `id`; `UNIQUE(company_id, id)`; FK to company and role; unique `(company_id, username)`. |
| `user_branch` | Composite PK `(company_id, user_id, branch_id)`; composite FKs to user and branch. |
| `policy` | `id`; `UNIQUE(company_id, id)`; composite FK to branch. Policy-number uniqueness remains unresolved pending BRD Open Point 6. |
| `policy_import_job` | Company-scoped job, source hash, storage key, status, row count and progress. Unique `(company_id, file_hash)` for source-file idempotency. |
| `policy_import_row_result` | Job, row number, outcome, correction details and error reason. Unique `(job_id, row_number)`. |
| `policy_import_quarantine` | Stores ambiguous source rows and review status without silently overwriting policy records. |
| `outbox_event` | Event ID, company, aggregate, event type, payload, publication status, retries and next-attempt time. |
| `claim_number_sequence` | Unique `(company_id, branch_id, financial_year)` and transactional `last_seq`. |
| `claim` | `id`; `UNIQUE(company_id, id)`; composite FKs to company-owned branch and policy; status and optimistic-lock version. |
| `claim_registration_request` | Company, authenticated actor/scope, idempotency key, request fingerprint and resulting claim ID. Unique constraint on the agreed idempotency scope and key. |
| `surveyor_assignment` | Claim, surveyor, assignment timestamps, active indicator and history. Enforce one active assignment per claim. |
| `assessment` | Claim, assessor, status and calculation version. |
| `assessment_item` | Assessment line items with material, claimed amount, depreciation and admissible amount. |
| `claim_document` | Claim, uploader, object key, file metadata, size, content type and supersession status. |
| `approval` | Claim, assessment, approver, decision, amount basis, idempotency key and timestamp. |
| `claim_history` | Claim, branch, actor, action, status transition, reason and timestamp. Append-only for the application role. |

### 8.2 Important Relationship Constraints

- Ensure an approval's `(company_id, assessment_id, claim_id)` references an assessment belonging to that same claim. A simple independent FK to `assessment_id` and another to `claim_id` is not sufficient to prove this relationship.
- Ensure a surveyor assignment references a user in the same company and validate that the user has the Surveyor role and is eligible for the claim's branch.
- Apply composite tenant FKs consistently to all tenant-owned child tables, not only the examples listed here.
- Do not assume a schema constraint alone enforces every role or workflow rule; use both database constraints and service-layer checks.

### 8.3 Monetary Precision

All monetary calculations use Java `BigDecimal`; floating-point types (`float`/`double`) are prohibited for money.

- Source policy values and currency inputs may use `NUMERIC(14,2)` where two decimal places are part of the source contract.
- Intermediate calculation values must retain sufficient scale to avoid premature rounding. A candidate such as `NUMERIC(18,6)` may be evaluated, but the final precision/scale must be validated against the approved calculation examples.
- Store the final rounded payable amount separately using the approved currency precision.
- Do not persist an intermediate result into a two-decimal column if doing so would round it before the calculation is complete.
- Final rounding is performed once, at the defined final calculation step, using `RoundingMode.HALF_UP`, subject to client confirmation.

---

## 9. Claim Numbering and Registration Idempotency

**[BRD Confirmed – R9]** Claim numbers are allocated per branch and financial year, must not be duplicated under concurrency, and cancelled claims retain their allocated numbers.

### 9.1 Proposed Number Format

**[Assumption – Needs Approval]**

`CLM/<BRANCH_CODE>/<FY>/<6-DIGIT-SEQ>`

Example: `CLM/PNQ/2026-27/000001`.

The financial year is proposed as 1 April through 31 March in the `Asia/Kolkata` timezone. The exact format requires approval.

### 9.2 Transactional Gapless Allocation

Use a row in `claim_number_sequence` for each company, branch and financial year.

1. Perform validations that do not require the sequence lock.
2. Begin a database transaction.
3. Ensure the sequence row exists using an insert-on-conflict operation.
4. Lock the row using `SELECT ... FOR UPDATE`.
5. Increment `last_seq`.
6. Insert the claim and initial history record in the same transaction.
7. Commit.

If the transaction rolls back, both the claim insert and sequence increment roll back. This provides no committed gaps caused by ordinary transaction rollback, provided all sequence updates and claim creation remain in the same database transaction. It does not protect against manual database edits, data corruption or unauthorized administrative changes; database access must therefore be restricted and audited.

Cancellation changes the claim's status and records a reason. It does not delete the claim or release its number.

### 9.3 Claim Registration Idempotency

**[Proposed Design]** Claim registration must accept an `Idempotency-Key`.

- Scope the key to the authenticated actor and company, or another explicitly approved request scope.
- Persist the key, a canonical request fingerprint and the resulting claim ID transactionally with claim creation.
- If the same key is retried with the same request fingerprint, return the previously created claim and its claim number.
- If the same key is reused with a different request fingerprint, reject the request with a conflict response.
- Concurrent requests using the same key must not create two claims.

This protects against a network timeout after a successful database commit. Numbering transactionality alone does not prevent duplicate business operations.

### 9.4 Planned Concurrency Test

Run at least 20 simultaneous registrations for the same branch and financial year. Verify unique consecutive committed numbers, correct rollback behaviour, and duplicate-request idempotency.

---

## 10. Claim Lifecycle and State Transitions

**[BRD Confirmed – R11, R12, R13, R14]**

The BRD-defined primary lifecycle is:

`REGISTERED → SURVEY_ASSIGNED → INSPECTED → ASSESSED → APPROVED or REJECTED → REPAIRED → SETTLED → CLOSED`

The exact handling of rejection, cancellation, reopening and settlement ownership requires clarification as listed below.

### 10.1 Confirmed and Unresolved Behaviour

| Behaviour | Status |
|---|---|
| Enforce the prescribed stage order and reject skipped transitions | BRD Confirmed |
| Validate transitions in the backend | BRD Confirmed |
| Record actor and timestamp for stage changes | BRD Confirmed |
| Reopen a closed claim within 30 days with a reason | BRD Confirmed, R13 Should Have |
| Destination stage after reopening | Open Client Question |
| Latest stage at which cancellation is allowed | Open Client Question |
| Whether rejected claims are terminal or later closed | Open Client Question |
| Role that records `SETTLED` after external payment | Open Client Question |
| Mandatory document list by claim type | Open Client Question |

### 10.2 Provisional State Diagram

```mermaid
stateDiagram-v2
  [*] --> REGISTERED
  REGISTERED --> SURVEY_ASSIGNED
  SURVEY_ASSIGNED --> INSPECTED
  INSPECTED --> ASSESSED
  ASSESSED --> APPROVED
  ASSESSED --> REJECTED
  APPROVED --> REPAIRED
  REPAIRED --> SETTLED
  SETTLED --> CLOSED
  CLOSED --> REOPENING_RULE_TBD: Reopen within 30 days with reason
  REGISTERED --> CANCELLATION_RULE_TBD: Cancellation with reason
```

`REJECTED`, cancellation and reopening destinations are intentionally not given additional transitions in this diagram until the business rules are confirmed. The diagram is not a complete implementation state machine.

### 10.3 Transition Protection

- Every transition is validated by a backend state machine and role/ownership checks.
- Use optimistic locking with a claim version to prevent lost updates.
- Use idempotency protection for state-changing requests where retries could create duplicate effects.
- Return `409 Conflict` for stale versions or invalid current-state transitions, with a consistent error contract.
- Required-document gating must be applied at the approved transition boundary. The BRD says claims cannot move past Assessed until required documents are present; the precise interpretation of “past Assessed” must be reflected consistently in the state machine.

---

## 11. Policy Management and Registration Validation

**[BRD Confirmed – R4–R10]**

- Policy records are read-only in ClaimFlow. No manual policy create/update/delete endpoint is provided.
- Search is company-scoped and branch-scoped according to the approved access model.
- Search fields: policy number, normalized vehicle registration number and mobile number.
- Registration must reject TP-only policies.
- Policy must be in force on the date of loss.
- Claim registration number must match the policy vehicle registration, subject to the unresolved `NEW` registration handling.
- Claims reported more than seven days after the date of loss require the BRD-prescribed Claims Manager note.

### 11.1 Policy Period

Evaluate policy dates using the `Asia/Kolkata` business timezone. For date-only policy fields, treat the policy as valid for the full inclusive start and end dates. If timestamps are used internally, implement the end date as an exclusive boundary at midnight on the following local date rather than relying on an imprecise `23:59:59` value.

### 11.2 Registration Number Normalization

A proposed normalization removes spaces and hyphens and converts letters to uppercase. Preserve the original source value separately for traceability. The `NEW` registration exception must follow OQ-14; do not automatically accept a mismatch or invent a registration number.

---

## 12. Policy CSV Import Architecture

### 12.1 Upload and Transactional Outbox

**[Proposed Design]**

1. Validate upload size and basic file type.
2. Compute SHA-256 and upload the source file to private durable object storage.
3. In one PostgreSQL transaction, create the import job and a `PENDING` outbox event containing only the job reference and storage key.
4. A scheduled publisher reads pending outbox rows using row locking (for example, `FOR UPDATE SKIP LOCKED`), publishes to RabbitMQ and waits for broker confirmation.
5. Mark the outbox event published only after broker confirmation. Failed attempts use bounded retry/backoff and operational alerting.

The object upload and database transaction cannot be made one atomic transaction across the two systems. If object upload succeeds but the database transaction fails, the system must record or discover the orphaned object and remove it through a safe cleanup process after a retention interval. Do not delete an object that may be referenced by a committed job.

### 12.2 Job State and Worker Recovery

Suggested job states:

`QUEUED → PROCESSING → COMPLETED`

Failure states and retry eligibility must be explicit, for example:

`PROCESSING → FAILED_RETRYABLE` or `PROCESSING → FAILED_FINAL`

Each job should record:

- `processing_started_at`
- `heartbeat_at`
- `worker_id`
- `last_processed_row`
- retry count and last error category
- total rows and per-outcome counters

**Worker lease and recovery design:**

1. A worker atomically claims a queued or retryable job using a conditional update or row lock.
2. Only the worker holding the active lease may process the job.
3. The worker periodically updates its heartbeat.
4. A recovery process identifies jobs with expired leases and makes them eligible for safe reclamation.
5. The next worker atomically acquires the job and resumes from the last committed checkpoint.
6. `UNIQUE(job_id, row_number)` prevents duplicate row-result records.
7. Policy upserts and row-result writes must be transactionally coordinated per chunk so that a row is not reported as loaded when its policy write did not commit.

A duplicate RabbitMQ delivery for a job already actively leased by another worker must not start a second processor. It may be acknowledged only after the system has safely established that another valid worker owns the job. Stale `PROCESSING` jobs must be recoverable; they must not be ignored indefinitely.

### 12.3 Chunk Processing and Completion

Process the CSV in bounded chunks (500 rows is a proposed starting value, not a confirmed requirement). For each chunk, persist policy changes, row outcomes and the checkpoint in a transaction.

The completion check must account for every input row exactly once:

`loaded + loaded_with_correction + left_out + quarantined = total_rows`

The report must expose the exact outcome definitions and reason for every corrected, excluded or quarantined row.

### 12.4 Duplicate File and Duplicate Policy Handling

- Enforce `UNIQUE(company_id, file_hash)` for source-file idempotency.
- Re-uploading the same file should return the existing job/report rather than starting a second import, unless an explicitly approved reprocessing mechanism is introduced.
- Do not enforce policy-number uniqueness until the client resolves BRD Open Point 6.
- Do not silently overwrite conflicting policy records.
- Exact duplicates and conflicting duplicates must have distinct, documented classification rules and row-level outcomes.
- Quarantined rows must remain visible in the report and review workflow.

### 12.5 Source CSV Observations – Verification Required

The following figures were reported during preliminary inspection of the 22,132-row file. **They are not independently verified in this document. Recalculate them directly from the exact source CSV before treating them as confirmed facts or using them for acceptance.**

| Field | Preliminary observation | Proposed handling |
|---|---|---|
| `POL_NO` | Duplicate policy numbers reported. Counts and group definitions require reconciliation. | Preserve source rows; classify exact duplicates separately from conflicting duplicates. |
| `INSURED`, `MOBILE` | Blank mobile values and inconsistent text formatting reported. | Normalize whitespace; permit null only where business rules allow; never log PII. |
| `REG_NO` | Mixed case/spacing and `NEW` values reported. | Preserve original value; normalize standard registrations; route `NEW` to approved exception handling. |
| `MAKE_MODEL` | Inconsistent casing and absent engine-capacity field reported. | Normalize presentation only; do not infer engine capacity. |
| `MFG_YR` | Two-digit years and future-year values reported. | Apply an approved century rule; quarantine future or invalid values pending confirmation. |
| `IDV` | Commas, currency prefixes, blanks or zero values reported. | Parse only defined formats; validate against cover type; retain original value and correction reason. |
| `COVER` | Multiple cover-type aliases reported. | Use an approved alias mapping; unknown values are left out or quarantined. |
| `START_DT`, `END_DT` | Multiple date formats and invalid date ranges reported. | Parse only documented formats; invalid or reversed periods require review. |
| `BRANCH` | Multiple branch-name aliases reported. | Map through a reviewed branch alias table; unknown values are not guessed. |
| `NCB` | Numeric and percentage-formatted values reported. | Normalize only validated formats and preserve source values. |
| `ADDON` | Multiple add-on tokens and delimiters reported. | Parse against an approved token dictionary; unknown tokens are flagged. |

**Required data audit output before sign-off:** total rows; distinct policy numbers; policy numbers appearing more than once; excess duplicate rows; exact duplicate rows; exact-duplicate groups; conflicting duplicate groups; and counts by each normalization/error category. These definitions must not overlap ambiguously.

---

## 13. Surveyor Assignment

**[BRD Confirmed – R18, R19; R20 is Should Have]**

- Build the eligible surveyor pool from active Surveyor users associated with the claim's company and branch.
- Propose the surveyor with the fewest open claims.
- The definition of an “open claim” must be confirmed or approved as a technical/business rule before workload balancing is finalized.
- Surveyors may access only claims assigned to them.
- Reassignment must preserve earlier surveyor notes and photographs. Retain assignment history rather than overwriting the previous assignment.
- Validate company, branch and Surveyor role at assignment time. A database FK alone does not prove branch eligibility.

---

## 14. Assessment and Calculation Design

**[BRD Confirmed – R21–R25 and Section 11 calculation rules]**

All calculations run server-side using `BigDecimal`. Do not use binary floating-point types for money.

### 14.1 Depreciation Schedule

The following rates are stated in the BRD and must be encoded from a versioned configuration or rule table rather than duplicated as magic numbers throughout the code.

- Rubber, nylon, plastic and batteries: 50%.
- Fibre: 30%.
- Glass: 0%.
- Labour: 0%.
- Painting: 50% depreciation on the material portion, with material portion treated as 25% of the painting bill where the BRD rule applies. The treatment of explicit garage splits requires resolution of OP-2.
- Metal depreciation by vehicle age:
  - Up to 6 months: 0%.
  - Over 6 months and up to 1 year: 5%.
  - Over 1 year and up to 2 years: 10%.
  - Over 2 years and up to 3 years: 15%.
  - Over 3 years and up to 4 years: 25%.
  - Over 4 years and up to 5 years: 35%.
  - Over 5 years and up to 10 years: 40%.
  - Over 10 years: 50%.

Vehicle age is calculated from 1 January of the manufacturing year to the date of loss, using the BRD's stated convention. Boundary cases must be covered by approved tests.

### 14.2 Excess and Missing Inputs

- Deduct compulsory and voluntary excess once from the calculated amount, according to the approved business rules.
- Engine capacity is not present in the preliminary CSV inspection. Do not infer it from make/model.
- Voluntary excess is not present in the preliminary CSV inspection. Do not silently default it to zero.
- Where a required input is unavailable, block finalization and request verified data until the client confirms an authoritative source or approved fallback.

### 14.3 Zero-Depreciation Add-On

The BRD specifies a two-claims-per-year limit. The period basis and counting statuses remain unresolved (OQ-4). Until resolved, the system must not automatically declare a claim eligible based on an assumed policy-year or financial-year rule. Eligibility should be represented as unresolved or require an approved manual decision with an audit record.

### 14.4 IDV and 75% Stop Rules

R24 contains two distinct checks:

1. Amount payable greater than IDV.
2. Repair amount greater than 75% of IDV.

The second check's basis is unresolved: gross claimed repair amount or post-depreciation admissible repair amount. Do not choose one silently. Implement the calculation as a configurable rule only after written confirmation.

### 14.5 Fictional Worked Example

The following example is illustrative only. It assumes a verified private car of no more than 1500 cc, a verified compulsory excess of ₹1,000, voluntary excess of ₹0, no zero-depreciation add-on, and the stated depreciation rates. The voluntary-excess value is not a default for real policies.

| Line | Type | Claimed (₹) | Depreciation | Depreciation amount (₹) | Admissible (₹) |
|---|---|---:|---:|---:|---:|
| Front bumper | Plastic | 8,500.00 | 50% | 4,250.00 | 4,250.00 |
| Left fender | Metal | 12,400.00 | 25% | 3,100.00 | 9,300.00 |
| Headlamp | Glass | 6,200.00 | 0% | 0.00 | 6,200.00 |
| Fender liner | Fibre | 3,100.00 | 30% | 930.00 | 2,170.00 |
| Engine bush | Rubber | 1,850.50 | 50% | 925.25 | 925.25 |
| Repair labour | Labour | 5,400.00 | 0% | 0.00 | 5,400.00 |
| Painting | 25% material × 50% depreciation | 8,000.00 | 12.5% effective | 1,000.00 | 7,000.00 |
| **Total** | | **45,450.50** | | **10,205.25** | **35,245.25** |
| Less compulsory excess | | | | | **1,000.00** |
| **Payable before final rounding** | | | | | **34,245.25** |
| **Final payable** | Rounded once using HALF_UP | | | | **₹34,245** |

With zero-depreciation applied to all eligible components under a confirmed rule: admissible amount before excess would be ₹45,450.50; after ₹1,000 excess, ₹44,450.50; final rounded amount would be ₹44,451.

This example is not a substitute for client-approved golden test cases.

### 14.6 Calculation Flow

```mermaid
flowchart TD
  A["Validated assessment inputs"] --> B{"Required data verified?"}
  B -- No --> C["Block finalization and request verified inputs"]
  B -- Yes --> D["Determine vehicle age"]
  D --> E{"Zero-dep eligibility confirmed and valid?"}
  E -- Yes --> F["Apply approved zero-dep rule"]
  E -- No --> G["Apply approved material and age depreciation"]
  F --> H["Calculate with BigDecimal; no intermediate rounding"]
  G --> H
  H --> I["Deduct approved compulsory and voluntary excess once"]
  I --> J["Apply final rounding"]
  J --> K{"IDV and 75% rules satisfied?"}
  K -- No --> L["Stop and flag; do not proceed to approval"]
  K -- Yes --> M["Persist assessment and calculation breakdown"]
```

---

## 15. Approval Workflow

**[BRD Confirmed – R26 and approval rules]**

- Claims Officer: up to ₹50,000.
- Claims Manager: above ₹50,000 and up to ₹2,00,000.
- Head of Motor Claims: above ₹2,00,000.
- A user must not approve an assessment they recorded.
- Rejection requires the BRD-prescribed reason code and a non-empty note, subject to confirmation of the exact reason list.

**[Open Design Decision]** Confirm which monetary figure determines the approval tier. Store the evaluated amount and the rule/version used so the approval decision can be audited.

Use optimistic locking and idempotency protection to prevent duplicate approval actions. The backend must enforce authority; hiding buttons in the UI is not sufficient.

---

## 16. Document Management and File Storage

**[BRD Confirmed – R15–R17]**

### 16.1 Storage

Use private durable object storage for claim attachments and source CSV files. Do not rely on an ephemeral application filesystem for files that must survive redeployments or restarts.

### 16.2 Validation and Access

- Enforce the 10 MB per-file limit at the reverse proxy/multipart layer and service layer.
- Validate actual content using magic bytes and a content-inspection library such as Apache Tika.
- Reject mismatches between claimed file type and actual content.
- Use generated UUID object keys; never use a user-supplied filename as a storage path.
- Store sanitized original filenames only as metadata.
- Require authentication and company/branch/claim authorization for downloads.
- Keep objects private; use short-lived authorized access only if an approved download mechanism requires it.
- Consider malware scanning before files are made available to other users.
- Record upload actor, timestamp, file size, detected type, checksum and supersession status.

### 16.3 Backup and Recovery

Specify and obtain approval for encryption at rest, retention period, backup frequency, restore testing, recovery point objective and recovery time objective. Bucket versioning or snapshots alone do not prove that recovery works; perform restore tests.

---

## 17. Audit and Security Architecture

### 17.1 Audit

- Record claim changes and stage transitions in the same database transaction as the business mutation.
- Include actor, branch, action, timestamp, reason and relevant before/after state fields.
- Revoke `UPDATE` and `DELETE` permissions on the audit table from the normal application database role.
- Define an allowlist of audit fields. Do not copy unrestricted request bodies into audit payloads.
- Protect audit access through role- and company-scoped authorization.
- Database-owner or migration credentials must be restricted and audited separately.

### 17.2 Personal Data

- Do not log customer names, mobile numbers, identity numbers, credentials, access tokens or full policy records.
- Use synthetic data in repositories, tests, screenshots and demonstrations.
- Redact sensitive fields in error responses and observability tools.

### 17.3 Authentication and Session Security

- Use Spring Security and a reviewed password-hashing configuration such as BCrypt.
- Define access-token lifetime, refresh-token rotation or renewal policy, logout semantics and revocation behaviour.
- Redis may support a revocation cache, but Redis availability must not silently bypass authorization or extend token validity.
- Define safe behaviour during Redis outage.
- Store secrets in environment/secret management, not source control.
- Apply rate limiting and generic authentication errors to login endpoints.

---

## 18. API Design Overview

All endpoints are proposed under `/api/v1`. Exact request/response schemas and authorization rules must be defined in the API specification before implementation.

| Group | Proposed endpoints | Authorization considerations |
|---|---|---|
| Auth | `POST /auth/login`, `POST /auth/logout`, `GET /auth/me` | Public login; authenticated session otherwise. |
| Organisation | `GET/POST /branches`, `GET/POST/PUT /users` | Admin writes; company and branch scope on reads. |
| Policies | `GET /policies`, `GET /policies/{id}` | Read-only; company/branch scope. |
| Claims | `POST /claims`, `GET /claims`, `GET /claims/{id}`, `POST /claims/{id}/cancel` | Role, company, branch and ownership checks. Registration supports idempotency. |
| Surveyors | `GET /claims/{id}/recommended-surveyors`, `POST /claims/{id}/assign-surveyor` | Approved assigning roles; same-company and branch validation. |
| Transitions | `POST /claims/{id}/transitions` | State machine, version and role checks. |
| Documents | `POST /claims/{id}/documents`, `GET /claims/{id}/documents/{docId}/download` | Size/type validation and scoped file access. |
| Assessments | `POST /claims/{id}/assessments`, `GET /claims/{id}/assessments/latest` | Assigned surveyor writes; scoped reads. |
| Approvals | `POST /claims/{id}/approvals` | Explicit authority tier, threshold basis, no self-approval and idempotency. |
| Print | `GET /claims/{id}/print/assessment-sheet`, `GET /claims/{id}/print/approval-note` | Scoped reads; validate against client formats. |
| Imports | `POST /imports/policies`, `GET /imports/policies/{jobId}`, `POST /imports/policies/{jobId}/retry`, `GET /imports/policies/{jobId}/report` | Admin upload/retry; report access to be confirmed. |
| Audit | `GET /claims/{id}/history` | Scoped read; role access to be confirmed. |

Every endpoint must specify: authentication requirement, role permission, company scope, branch scope, surveyor ownership condition, request validation, error responses and audit behaviour.

---

## 19. Non-Functional Requirements and Performance Plan

All figures below are planned verification targets, not measured results.

| Category | Planned target | Verification |
|---|---|---|
| Claim open latency | BRD says claim should open in approximately 2 seconds. Define API and browser targets separately during technical review. | API load test plus browser performance test. |
| Concurrent users | 120 simultaneous active users, with agreed error-rate and workload mix. | k6/JMeter staging test. |
| Numbering concurrency | 20 concurrent registrations in one branch produce consecutive committed numbers. | JUnit 5 + Testcontainers. |
| Tenant security | No cross-company data exposure. | Automated integration/security tests. |
| Calculation correctness | Exact match to approved golden examples. | Parameterized calculation tests. |
| Import reliability | Recover from worker crash without duplicate row outcomes or lost committed work. | Fault-injection integration tests. |
| File durability | Files remain available after restart/redeployment and can be restored from backup. | Deployment and restore tests. |

Do not claim a performance target has been achieved until the test has run in a documented environment with results.

---

## 20. Testing and Acceptance Strategy

**[Planned – Not Yet Implemented or Executed]**

1. **Claim numbering:** Concurrent registrations, transaction rollback, cancelled-claim number retention and idempotent retry after simulated network timeout.
2. **Tenant and branch isolation:** Cross-company and out-of-branch access, direct ID lookup, native query and file-download tests.
3. **Database integrity:** Composite FK violations, approval-to-assessment-to-claim consistency and surveyor assignment constraints.
4. **Surveyor workflow:** Assigned-only access, reassignment history and preservation of prior notes/photos.
5. **CSV import:** Duplicate file upload, object-storage orphan cleanup, outbox retry, broker redelivery, worker crash, expired lease recovery, two-worker contention, checkpoint resume and row-total reconciliation.
6. **Lifecycle:** Valid transitions, invalid jumps, stale versions, cancellation guardrails and reopened-claim behaviour after business decisions are approved.
7. **Documents:** 10 MB boundary, invalid content, renamed executable, malware scanning if provided, unauthorized download and backup/restore.
8. **Assessment:** Every material rate, vehicle-age boundary, painting split, labour, excess, zero-dep eligibility, rounding and IDV/75% rules.
9. **Approvals:** Threshold boundaries, authority assignment, no self-approval, amount basis, rejection reasons and duplicate request idempotency.
10. **Audit and privacy:** Append-only application permissions, audit completeness, PII redaction and synthetic test data.
11. **Print documents:** Field-by-field and layout comparison with the client-supplied PDF.
12. **Frontend and API:** TypeScript build, validation, role-specific UI and backend authorization tests.

Tests must be labelled as planned until they have actually run. Store test evidence and results with the release review.

---

## 21. Risks, Open Questions and Decision Log

### 21.1 Open Questions Register

| ID | Question | Why it matters | Provisional handling (not approved) | Owner |
|---|---|---|---|---|
| OP-1 | What happens when the garage's final bill differs from the assessment? | Reassessment and repair workflow. | No assumed reconciliation rule. | Vinod Shetty |
| OP-2 | How is painting split when the garage bill does not show material/labour separately? | Calculation accuracy. | Apply BRD's 25% material / 75% labour convention only where confirmed applicable. | Vinod Shetty |
| OP-3 | Where is voluntary excess sourced? | Required for payable calculation. | Do not default to zero; require verified source/input. | Sandeep Bhosale / Hemant Gokhale |
| OP-4 | How is the two-claims-per-year zero-dep limit counted? | Eligibility decision. | Do not automatically finalize eligibility until confirmed. | Sandeep Bhosale |
| OP-5 | How is engine capacity obtained? | Determines compulsory excess. | Do not infer from make/model; require verified source. | Archana Kale |
| OP-6 | Which row is authoritative when policy numbers appear more than once with different dates/details? | Policy coverage and import integrity. | Quarantine conflicting records pending client resolution. | Hemant Gokhale |
| OQ-7 | Which stage does a reopened closed claim return to? | State-machine design. | No assumed destination. | Sandeep Bhosale |
| OQ-8 | Up to which stage may a claim be cancelled? | Prevents inappropriate cancellation. | No final cutoff until confirmed. | Sandeep Bhosale |
| OQ-9 | Which role records the Repaired-to-Settled transition? | Finance pays externally. | Do not assign final permission until confirmed. | Sandeep Bhosale / Hemant Gokhale |
| OQ-10 | What is the exact mandatory document list per claim type? | Required-document gate. | Keep checklist configurable; proposed examples are not approved. | Archana Kale |
| OQ-11 | Is Head of Motor Claims a seventh role or an authority designation on an existing user? | Approval routing and user administration. | Explicit authority assignment is proposed, pending approval. | Sandeep Bhosale / Team Lead |
| OQ-12 | Does the 75% IDV threshold use gross claimed repair amount or post-depreciation admissible amount? | Stop/flag decision. | Do not finalize the rule until confirmed. | Hemant Gokhale / Vinod Shetty |
| OQ-13 | Is REJECTED terminal, or can it transition to CLOSED? | Lifecycle and reporting. | Treat as unresolved; do not implement an extra transition without approval. | Sandeep Bhosale |
| OQ-14 | How should policies with `REG_NO = NEW` be handled? | Registration matching. | Require approved manual verification process. | Archana Kale |
| OQ-15 | How should future manufacturing years or invalid years be handled? | Vehicle-age calculation. | Quarantine invalid/future values pending source verification. | Hemant Gokhale |
| OQ-16 | Which amount determines the R26 approval tier? | Correct approver selection. | Do not assume gross, admissible or payable basis. | Client / Technical Lead |
| OQ-17 | What is the approved source and retention policy for uploaded files? | Security, storage cost and recovery. | Private durable object storage with policy pending approval. | Technical Lead / Client |
| OQ-18 | What are the exact out-of-branch access semantics and Finance visibility rules? | Authorization consistency. | Specify endpoint-by-endpoint before implementation. | Team Lead / Client |

### 21.2 Decision Log

| ID | Topic | Proposed decision | Status |
|---|---|---|---|
| D-01 | Architecture | Spring Boot modular monolith + React SPA. | Proposed |
| D-02 | Tenant isolation | Composite tenant FKs + explicit scoped authorization. | Proposed |
| D-03 | CSV reliability | Transactional outbox + RabbitMQ confirms + recoverable worker lease. | Proposed |
| D-04 | Duplicate policies | Quarantine conflicts; defer policy-number uniqueness pending OP-6. | Pending |
| D-05 | Claim numbering | Transactional row lock per company/branch/FY. | Proposed |
| D-06 | Registration retries | Idempotency key and request fingerprint. | Proposed |
| D-07 | Head of Motor Claims | Explicit authority assignment; no automatic Admin authority. | Pending |
| D-08 | File storage | Private durable object storage. | Pending |
| D-09 | Monetary precision | BigDecimal; sufficient intermediate scale; final rounding once. | Proposed |
| D-10 | Rejected/reopened lifecycle | Do not finalize transitions until OQ-7/OQ-13 resolved. | Pending |

---

## 22. Deployment and Development Environment

### 22.1 Local Development

A proposed Docker Compose environment includes:

- PostgreSQL
- Redis
- RabbitMQ with management interface
- MinIO for local S3-compatible object storage

Flyway manages schema migrations. Application configuration and secrets must be supplied through local environment variables or a secure development configuration, not committed to Git.

### 22.2 CI

GitHub Actions should run:

- Backend compilation and unit tests.
- PostgreSQL/Redis/RabbitMQ Testcontainers integration tests.
- Frontend lint, type-check and production build.
- Secret scanning and PII checks.
- Migration validation.

### 22.3 Staging

Render is a proposed hosting target, subject to validation of service compatibility, persistent dependencies, network access, backup capabilities and cost. Use managed PostgreSQL/Redis where appropriate, a hosted RabbitMQ provider, and private durable object storage. Do not assume an application container's local filesystem is persistent.

---

## 23. Review and Approval

**Document status: Draft – Pending Technical Review and Approval**

| Reviewer | Role | Comments | Decision | Date |
|---|---|---|---|---|
| | Project Team Lead / Mentor | | | |
| | Backend Technical Reviewer | | | |
| | Frontend Technical Reviewer | | | |
| | QA / Acceptance Reviewer | | | |
| | Client Business Representative | | | |

### 23.1 Approval Conditions

Before this SDD is treated as approved:

1. Technical reviewers must approve the architecture, schema, security model and implementation feasibility.
2. Client/business stakeholders must resolve the open questions that affect business behaviour.
3. CSV statistics must be independently recalculated from the supplied source file and reconciled using explicit definitions.
4. Print-document requirements must be checked against the actual client-supplied templates.
5. Planned tests and performance targets must remain clearly distinguished from completed test evidence.
6. The approved version and decision log must be stored in the project repository with reviewer identity and approval date.

---

**End of Document – ClaimFlow SDD v0.3 (Draft for Technical Review)**
