# Small and Medium Enterprise (SME) Loans

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: LOAN-PRD-003 · Version 2 · Owner: SME Banking

## Who qualifies
Businesses with annual turnover between EGP 1 million and EGP 200 million, at least 2 years of activity, a valid commercial register and a business current account with the bank.

## Loan types
- Working capital loan: up to 12 months, renewable, up to 25% of annual turnover.
- Equipment loan: 12 to 60 months, up to 80% of the equipment price.
- Start-up support programme: for businesses under 2 years old, up to EGP 1,000,000, with a guarantee from the simulated SME guarantee fund.

## Interest
SME loans are priced at the simulated central bank SME initiative rate of 5% declining for turnover below EGP 50 million, and 15% for larger businesses.

## Required documents
1. Valid commercial register extract (issued within 3 months) and tax card.
2. Financial statements for the last 2 years (audited if turnover is above EGP 10 million).
3. National IDs of the owners and authorised signatories.
4. Account statement of the business account for the last 12 months.

## Service request fields
An SME loan inquiry is created as LOAN_SERVICE_INQUIRY and must include the national ID of the requesting owner, the business account number and the commercial register number. Requests without the commercial register number are rejected by validation.

## Approval
Every SME loan needs supervisor approval and a credit study by the SME credit team, which takes up to 10 working days.
