# Service Requests and Supervisor Approval Rules

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: OPS-POL-001 · Version 2 · Owner: Branch Operations

## Request categories and required fields
| Category | Used for | Required fields |
|---|---|---|
| CARD_SERVICE_INQUIRY | Card issuance, replacement, limit changes | National ID (14 digits), account number |
| ACCOUNT_SERVICE_INQUIRY | Certificates, closures, mobile number changes | National ID (14 digits), customer full name |
| LOAN_SERVICE_INQUIRY | Personal and SME loan inquiries | National ID (14 digits), account number, commercial register number |

## Lifecycle
Every request follows DRAFT, then PENDING_APPROVAL, then APPROVED or REJECTED, then EXECUTED. Only the employee who created a draft can edit or submit it. A submitted request cannot be edited by the employee.

## Supervisor decisions
A supervisor can approve, reject with a written reason, or edit and approve. The supervisor's identity, decision, time and any changed fields are recorded in the audit history. A supervisor cannot approve a request they created themselves.

## Execution
Only approved requests are executed. Execution is simulated by the system and happens once; a request that is already EXECUTED cannot be executed again.

## What the copilot may do
The copilot may prepare a draft request for the employee. It can never submit, approve, reject or execute a request.
