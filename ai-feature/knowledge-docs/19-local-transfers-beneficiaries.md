# Local Transfers and Beneficiary Management

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: TRF-PRC-001 · Version 3 · Owner: Payments Operations

## Transfer channels
Customers can send local transfers in Egyptian pounds from internet banking, the mobile app or any branch. Transfers to another customer of the same bank are credited instantly. Transfers to another local bank are sent through the simulated national clearing system (ACH) and are credited the same working day if sent before 13:00, otherwise the next working day.

## Fees
- Same bank: free.
- Another local bank through internet banking or the mobile app: EGP 5.
- Another local bank at the branch: EGP 15.
Fees are taken from the Schedule of Fees and Charges (FIN-FEE-001). Branch employees cannot waive them.

## Daily limits
| Channel | Daily limit |
|---|---|
| Mobile app and internet banking | EGP 200,000 |
| Branch (customer present) | No channel limit, subject to balance |
| Instant payment address (IPN) | EGP 120,000 |

## Adding a beneficiary
1. A new beneficiary is added in the app under Transfers > Beneficiaries > Add, with the beneficiary name, bank and IBAN (29 characters, starting with EG).
2. The customer confirms with a one-time password (OTP) sent to the registered mobile number.
3. For security, transfers to a new beneficiary are limited to EGP 10,000 during the first 24 hours.

## Wrong transfers
The bank cannot reverse a completed transfer without the beneficiary's consent. If a customer sent money to the wrong account, the employee creates an ACCOUNT_SERVICE_INQUIRY service request with the national ID and the customer full name, and writes "recall of wrong transfer" with the transfer reference in the notes. A supervisor must approve the recall request. The receiving bank answers within 10 working days.
