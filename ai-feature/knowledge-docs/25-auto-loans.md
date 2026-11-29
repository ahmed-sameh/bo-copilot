# Auto (Car) Loans

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: LOAN-PRD-005 · Version 2 · Owner: Retail Lending

## Who qualifies
Customers aged 21 to 60 with a minimum net monthly income of EGP 8,000. The loan must end before the customer reaches 65.

## Loan terms
- New cars: up to 80% of the car price, tenor up to 7 years.
- Used cars (not older than 5 years): up to 60% of the valuation, tenor up to 5 years.
- Maximum amount: EGP 3 million.
- Monthly instalment: must not exceed 50% of the net monthly income, including other loans.
- Interest: simulated flat rate of 11% per year for new cars from partner dealers, 13% for other cars.

## Required documents
1. National ID and salary certificate.
2. Account statement for the last 6 months.
3. Price offer from the dealer (new car) or the car licence and a valuation report (used car).
4. A copy of the customer's driving licence.

## Insurance and ownership
Comprehensive car insurance is mandatory for the whole tenor, with the bank named as beneficiary. The car is registered with a restriction in favour of the bank at the traffic department. The restriction is removed only after the loan is fully paid.

## Service request
An auto loan inquiry is created as LOAN_SERVICE_INQUIRY with the national ID, the account number and the commercial register number of the employer. It needs supervisor approval. The answer is given within 5 working days.

## Late payments
A late instalment is charged a late fee of 2% of the instalment. After 3 late instalments, the case is moved to the Collections Unit.
