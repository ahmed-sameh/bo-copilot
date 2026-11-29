# Fraud Alerts and Customer Scam Awareness

> SYNTHETIC TRAINING DOCUMENT for the BM Operations Copilot graduation project. Not an official Banque Misr policy.

Document code: SEC-PRC-004 · Version 3 · Owner: Fraud Prevention Unit

## The bank will never ask for
The bank never asks the customer, by phone, SMS, email or social media, for their card PIN, full card number, CVV, internet banking password or one-time password (OTP). Employees must repeat this message to every customer who reports a suspicious call.

## Common scams
- Fake call from "the bank" asking to "update data" or "stop a suspicious transaction" by sharing an OTP.
- SMS with a link to a fake bank login page.
- Fake prize or loan offer that needs a small "fee" first.
- Someone who sends money "by mistake" and asks for it back to another account.

## When a customer reports a scam
1. Block the affected card immediately (see CARD-PRC-003) and suspend internet and mobile banking access.
2. Ask the customer to change their password once access is restored.
3. Record the time, the phone number or link used, and the transactions the customer does not recognise.
4. Create a CARD_SERVICE_INQUIRY service request with the national ID and the account number, and write "fraud report" in the notes. The Fraud Prevention Unit reviews it within 2 working days.
5. Advise the customer to file a police report. It is needed for any refund claim.

## Fraud alerts from the bank
The fraud monitoring system sends an SMS and may temporarily block a card when it sees an unusual transaction, for example a large online purchase abroad. The customer confirms or denies the transaction through the call centre on 19888 (simulated number). A card blocked by a fraud alert can be unblocked after the customer confirms the transaction. This is different from a LOST or STOLEN block, which is permanent.

## Refunds
If the customer shared an OTP or PIN, the bank is not liable for the loss. Refunds for transactions the customer did not authorise and did not enable are decided by the Fraud Prevention Unit within 45 days.
