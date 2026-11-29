# International Transfers (SWIFT)

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: TRF-PRC-002 · Version 5 · Owner: Payments Operations

## Who can send
Any customer with a foreign currency account (USD, EUR, GBP or SAR) can send an international transfer. Transfers are sent from the foreign currency account only. To send from an EGP account, the customer must first buy the currency (see FX-PRD-001).

## Required information
1. Beneficiary full name and address.
2. Beneficiary IBAN or account number, and the bank SWIFT/BIC code (8 or 11 characters).
3. Purpose of transfer, chosen from the purpose list (family support, education, medical treatment, trade payment, other).
4. For amounts above USD 10,000 or the equivalent, a supporting document for the purpose (invoice, university letter, hospital letter).

## Fees and timing
The fee is 0.5% of the amount, minimum USD 15 and maximum USD 100, as in FIN-FEE-001. Correspondent bank charges may be deducted on the way. Transfers received before 12:00 are sent the same working day and usually arrive in 1 to 3 working days.

## Compliance checks
Every outgoing transfer is screened against the sanctions lists. A transfer that matches a name on the list is held by the Compliance Unit, and the employee must not tell the customer the reason for the hold (no tipping off). Transfers to high-risk countries need Compliance approval before sending.

## Incoming transfers
Incoming SWIFT transfers are credited in the currency received. If the account currency is different, the amount is converted at the bank buying rate of the day.

## Tracking and amendments
Customers can ask for the SWIFT tracking reference (UETR) at the branch. An amendment or cancellation after sending costs USD 25 and is requested through an ACCOUNT_SERVICE_INQUIRY service request with supervisor approval.
