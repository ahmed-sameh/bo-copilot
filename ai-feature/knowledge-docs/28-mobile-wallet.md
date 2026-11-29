# Mobile Wallet (BM Wallet)

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: DIG-PRD-003 · Version 2 · Owner: Digital Banking

## What it is
BM Wallet (simulated product name) is an e-wallet linked to the customer's mobile number. It does not need a bank account. It can be used to send and receive money, pay bills and withdraw cash at bank ATMs without a card.

## Registration
1. Any Egyptian aged 16 or over with a national ID and a mobile line in their own name can register.
2. Registration is done from the wallet app or at a branch. At the branch, the employee checks the national ID and confirms that the mobile line is registered to the customer.
3. The customer sets a 6-digit wallet PIN. Employees must never ask for or write down the PIN.

## Limits
| Item | Limit |
|---|---|
| Wallet balance | EGP 100,000 |
| Daily transactions | EGP 60,000 |
| Monthly transactions | EGP 200,000 |

## Fees
Sending money to another wallet costs 0.5% of the amount, minimum EGP 1 and maximum EGP 15. Cash withdrawal at a bank ATM using a wallet code costs EGP 5. Receiving money is free.

## Linking to a bank account
A wallet can be linked to the customer's bank account to move money between them for free. Linking is done at a branch and is recorded as an ACCOUNT_SERVICE_INQUIRY service request with the national ID and the customer full name.

## Lost phone or SIM
The customer must call the call centre immediately to suspend the wallet. The balance stays safe. To reactivate, the customer replaces the SIM with the mobile operator and visits a branch with the national ID.
