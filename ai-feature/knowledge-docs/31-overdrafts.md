# Overdraft Facilities

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: LOAN-PRD-006 · Version 4 · Owner: Retail Lending

## Types of overdraft
- Secured overdraft: against a deposit or savings certificate held at the bank. The limit is up to 90% of the deposit value. The deposit stays blocked while the overdraft is used.
- Salary overdraft: for payroll customers, up to 3 times the net monthly salary.

## Interest
Interest is charged only on the amount used, calculated daily and debited monthly.
- Secured overdraft: simulated rate of 2% above the deposit rate.
- Salary overdraft: simulated rate of 22% per year.

## Requesting an overdraft
1. Check the customer's identity and that the account is active.
2. For a secured overdraft, confirm the deposit or certificate number and maturity date. The overdraft cannot run longer than the deposit.
3. Create a LOAN_SERVICE_INQUIRY service request with the national ID, the account number and the commercial register number of the employer (salary overdraft) or of the customer's business if any. In the notes, write "overdraft" and the requested limit.
4. All overdrafts need supervisor approval. Salary overdrafts also need a recent salary certificate.

## Renewal
Overdraft limits are valid for 12 months and are renewed automatically if the account has no arrears and the salary or deposit is still in place.

## Exceeding the limit
Transactions that exceed the approved limit are rejected. If a fee or interest debit pushes the account over the limit, an extra 2% per year is charged on the excess amount until it is repaid.

## Cancelling
The customer can cancel the overdraft at any time after paying back the amount used. The blocked deposit is released the same day.
