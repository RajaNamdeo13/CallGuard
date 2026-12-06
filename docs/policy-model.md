# Policy model

The whole-trace reference evaluator applies deterministic checks over a call's typed event list: identity before account fetch (P1), consent before agent content or tool activity (P2), DNC check before outbound dialing (P3), a fixed Asia/Kolkata calling-time check (P4), sensitive patterns (P5), requested-human transfer completion (P6), duplicate recognized side-effect tool calls by idempotency key (P7), duration and silence thresholds (P8), and literal prohibited-phrase matching in agent utterances (P9).

For API ingestion, the P5 check examines each transient incoming event before sanitization; the stored event is masked, and any P5 finding contains only masked evidence. The integration test covers one synthetic card-number payload and selected API responses. P5 is regex-based and has no Luhn, Verhoeff, or PAN format validation, so it can miss or misclassify values.

Configured policy `enabled`, severity, and parameters are not honored consistently by evaluation. Calling timezone, thresholds, and phrase lists are fixed. P6 does not enforce a turn count. Literal phrase checks miss paraphrases. These checks are not a production safety guarantee or legal compliance control. No detector-quality score is measured.
