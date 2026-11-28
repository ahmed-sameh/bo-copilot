# Lost or Stolen Card Procedure

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: CARD-PRC-003 · Version 4 · Owner: Cards Fraud Unit

## Immediate blocking
When a customer reports a lost or stolen card, the employee must block the card immediately, before any other step. Blocking is done from the card system with reason code LOST or STOLEN. A blocked card can never be unblocked; it can only be replaced.

The customer can also block the card 24/7 through the call centre on 19888 (simulated number) or from the mobile app under Cards > Block card.

## Customer liability
The customer is not liable for transactions made after the time the card was blocked. For transactions made before blocking, the customer may file a dispute within 30 days of the transaction date. PIN-based transactions made before blocking are the customer's responsibility.

## Replacement after loss or theft
1. Confirm the card is blocked.
2. Verify the customer's identity with the original national ID.
3. Create a CARD_SERVICE_INQUIRY service request with the national ID and the account number, and write "replacement after loss" in the notes.
4. The replacement fee is EGP 100 for Classic and Gold cards and EGP 150 for Platinum cards. The fee is waived if a police report for theft is presented within 7 days.
5. The replacement card has a new card number. It is delivered to the branch within 5 working days.

## Disputed transactions
Disputes are submitted with the dispute form and a copy of the customer's national ID. The Cards Fraud Unit gives a first answer within 10 working days and a final answer within 45 days.
