# ATM Issues: Retained Cards and Cash Not Dispensed

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: CARD-PRC-006 · Version 3 · Owner: ATM Operations

## Card retained by an ATM
An ATM keeps the card after 3 wrong PIN entries, a technical error, or if the card was not taken within 30 seconds.
- Bank ATM: the card is kept in the ATM safe and sent to the owning branch within 2 working days. The customer collects it with the original national ID. The card is not blocked automatically.
- Another bank's ATM: the card is destroyed for security. The customer must request a replacement through a CARD_SERVICE_INQUIRY service request with the national ID and the account number. The replacement fee for a damaged card applies (EGP 50).

## Cash not dispensed but account debited
1. Ask for the ATM location, date, time and amount.
2. Check the transaction in the card system.
3. If the ATM belongs to the bank, ATM Operations balances the machine and refunds the customer within 3 working days.
4. If the ATM belongs to another bank, a chargeback is raised through the simulated national switch. The answer comes within 15 working days.
5. The employee records the case as a CARD_SERVICE_INQUIRY service request and writes "ATM dispute" with the ATM number in the notes.

## Partial cash
If the ATM gave less cash than requested, the same dispute steps apply. The customer must not be refunded at the branch before the ATM is balanced.

## Daily ATM limits
| Card | Daily cash withdrawal |
|---|---|
| Classic | EGP 30,000 |
| Gold | EGP 50,000 |
| Platinum | EGP 100,000 |

## Safety advice for customers
Cover the keypad when entering the PIN, never accept help from strangers at the ATM, and report any device attached to the card slot to the call centre on 19888 (simulated number).
