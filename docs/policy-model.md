# Policy model

Each policy is a small monitor over a call trace. P1 requires identity verification before account disclosure. P2 requires consent before substantive content. P3 requires a do-not-call check before outbound dialing. P4 checks a configurable local-time window. P5 identifies and masks Luhn-valid cards, Aadhaar-like values, OTPs, and account numbers. P6 requires a transfer within a configured turn limit. P7 rejects duplicate side-effecting tool calls by idempotency key. P8 bounds duration and silence. P9 normalizes and matches editable prohibited phrases.

The first release uses lexical matching for P9. Paraphrases may be missed and must be measured on a held-out set. Regulatory calling windows are configurable and require legal verification before production use. The verdict path intentionally contains no LLM.
