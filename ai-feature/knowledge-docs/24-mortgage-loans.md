# Mortgage (Home) Loans

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: LOAN-PRD-004 · Version 3 · Owner: Retail Lending

## Who qualifies
Egyptian nationals aged 21 to 60 at the start of the loan, with a minimum net monthly income of EGP 10,000 and at least 2 years in the same job (or 3 years of activity for self-employed customers). The loan must end before the customer reaches 65 years old.

## Loan terms
- Purpose: buying a finished residential unit, or finishing a unit the customer owns.
- Amount: up to 80% of the unit value as assessed by the bank's approved valuer, maximum EGP 10 million.
- Tenor: 5 to 20 years.
- Monthly instalment: must not exceed 40% of the net monthly income.
- Interest: simulated rate of 8% declining under the low and middle income housing initiative, or 18% for other customers.

## Required documents
1. National ID and a recent salary certificate (or tax card and commercial register for self-employed).
2. Account statement for the last 6 months.
3. Preliminary sale contract and the unit registration documents.
4. Valuation report from an approved valuer (fee EGP 2,000, paid by the customer).

## Insurance
Life insurance for the borrower and fire insurance for the unit are mandatory for the whole tenor.

## Service request
A mortgage inquiry is created as LOAN_SERVICE_INQUIRY with the national ID and the account number. Because the validation requires a commercial register number, employed customers enter the number from the employer's register written on the salary certificate. Every mortgage needs supervisor approval and a credit study, which takes up to 15 working days.

## Early settlement
Early settlement is allowed after 12 months. The fee is 2% of the remaining principal.
