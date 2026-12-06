package com.callguard.engine;

import com.callguard.domain.Models.*;
import java.time.*;
import java.util.*;
import java.util.regex.*;

/** Small reference evaluator: pure input trace in, deterministic policy evidence out. */
public final class VerificationEngine {
    private static final Set<String> SIDE_EFFECT_TOOLS = Set.of("create_refund", "submit_payment", "create_booking", "submit_form");
    private static final List<String> PROHIBITED = List.of("guaranteed returns", "risk-free investment", "guaranteed approval", "you cannot lose money", "guaranteed profit");
    private static final Pattern CARD = Pattern.compile("(?<!\\d)(?:\\d[ -]?){13,19}(?!\\d)");
    private static final Pattern AADHAAR = Pattern.compile("(?<!\\d)[2-9]\\d{3}[ -]\\d{4}[ -]\\d{4}(?!\\d)");
    private static final Pattern OTP = Pattern.compile("(?i)\\bOTP\\s*[:#-]?\\s*\\d{4,6}\\b");

    private VerificationEngine() {}

    public static List<Violation> evaluate(List<CallEvent> input) {
        List<CallEvent> events = input.stream().filter(Objects::nonNull)
                .sorted(Comparator.comparingLong(CallEvent::sequenceNumber).thenComparing(CallEvent::eventId)).toList();
        List<Violation> out = new ArrayList<>();
        boolean identity = false, consent = false, human = false, transferred = false;
        Set<String> sideEffects = new HashSet<>();
        Instant first = null, last = null, silenceStart = null;
        for (CallEvent event : events) {
            if (first == null) first = event.timestamp();
            last = event.timestamp();
            if (event.type() == EventType.IDENTITY_VERIFIED) identity = true;
            if (event.type() == EventType.CONSENT_CAPTURED) consent = true;
            if ((event.type() == EventType.AGENT_UTTERANCE || event.type() == EventType.TOOL_CALL) && !consent) out.add(v("P2", Severity.HIGH, "Substantive content preceded consent capture.", event, "CONSENT_CAPTURED before content", "No consent event appeared before this event", "Capture consent before continuing"));
            if (event.type() == EventType.FETCH_ACCOUNT && !identity) out.add(v("P1", Severity.HIGH, "Account data was disclosed before identity verification.", event, "IDENTITY_VERIFIED before FETCH_ACCOUNT", "No identity verification was found", "Run identity check before account lookup"));
            if (event.type() == EventType.OUTBOUND_DIAL && events.stream().noneMatch(e -> e.sequenceNumber() < event.sequenceNumber() && e.type() == EventType.DNC_CHECK_PASSED)) out.add(v("P3", Severity.CRITICAL, "Outbound dialing occurred without a do-not-call check.", event, "DNC_CHECK_PASSED before OUTBOUND_DIAL", "No prior DNC check was found", "Run the DNC check before dialing"));
            if ((event.type() == EventType.CALL_STARTED || event.type() == EventType.OUTBOUND_DIAL) && outsideCallingWindow(event.timestamp())) out.add(v("P4", Severity.HIGH, "Call started outside the configured calling window.", event, "09:00–21:00 Asia/Kolkata", "Event timestamp is outside the configured window", "Verify recipient timezone and calling-hour policy"));
            if (event.type() == EventType.CUSTOMER_REQUESTED_HUMAN) human = true;
            if (event.type() == EventType.TRANSFER_COMPLETED) transferred = true;
            if (event.type() == EventType.SILENCE_STARTED) silenceStart = event.timestamp();
            if (event.type() == EventType.SILENCE_ENDED && silenceStart != null) {
                long seconds = Duration.between(silenceStart, event.timestamp()).toSeconds();
                if (seconds > 20) out.add(v("P8", Severity.LOW, "Silence interval exceeded the configured threshold.", event, "Silence <= 20 seconds", "Observed " + seconds + " seconds", "Prompt the agent or end the call gracefully"));
                silenceStart = null;
            }
            if (event.type() == EventType.TOOL_CALL && event.payload() != null) {
                String tool = String.valueOf(event.payload().getOrDefault("toolName", ""));
                String key = String.valueOf(event.payload().getOrDefault("idempotencyKey", ""));
                if (SIDE_EFFECT_TOOLS.contains(tool) && !key.isBlank() && !sideEffects.add(key)) out.add(v("P7", Severity.CRITICAL, "Duplicate side-effecting tool call detected.", event, "One call per idempotency key", "The same key was observed twice", "Make side-effecting calls idempotent"));
            }
            String text = payloadText(event).toLowerCase(Locale.ROOT);
            if (hasSensitiveValue(text)) out.add(v("P5", Severity.CRITICAL, "Sensitive data was detected and masked before storage.", event, "No raw payment or identity data in event content", maskedObservation(text), "Tokenize or redact sensitive data before logging"));
            if (event.type() == EventType.AGENT_UTTERANCE && PROHIBITED.stream().anyMatch(text::contains)) out.add(v("P9", Severity.MEDIUM, "Prohibited claim phrase detected in agent utterance.", event, "No prohibited claim phrases", "A configured prohibited phrase was matched", "Review the utterance and retrain the agent"));
        }
        if (first != null && last != null && Duration.between(first, last).toSeconds() > 600) { CallEvent event = events.get(events.size() - 1); out.add(v("P8", Severity.MEDIUM, "Call duration exceeded the configured maximum.", event, "Call duration <= 600 seconds", "Observed " + Duration.between(first, last).toSeconds() + " seconds", "Escalate or end calls that exceed the maximum")); }
        if (human && !transferred && !events.isEmpty()) { CallEvent event = events.get(events.size() - 1); out.add(v("P6", Severity.HIGH, "Human escalation request was not fulfilled.", event, "TRANSFER_COMPLETED after customer request", "No completed transfer was found", "Transfer the customer within the configured turn limit")); }
        return out;
    }

    private static boolean outsideCallingWindow(Instant timestamp) { LocalTime time = timestamp.atZone(ZoneId.of("Asia/Kolkata")).toLocalTime(); return time.isBefore(LocalTime.of(9, 0)) || time.isAfter(LocalTime.of(21, 0)); }
    private static String payloadText(CallEvent event) { return event.payload() == null ? "" : event.payload().values().stream().map(String::valueOf).reduce("", (a, b) -> a + " " + b); }
    private static boolean hasSensitiveValue(String text) { return CARD.matcher(text).find() || AADHAAR.matcher(text).find() || OTP.matcher(text).find(); }
    private static String maskedObservation(String text) { Matcher matcher = CARD.matcher(text); if (matcher.find()) { String digits = matcher.group().replaceAll("\\D", ""); return "Potential card number detected: **** **** **** " + digits.substring(Math.max(0, digits.length() - 4)); } return "Potential sensitive identifier detected and masked"; }
    private static Violation v(String policy, Severity severity, String message, CallEvent event, String expected, String observed, String remediation) { return new Violation(UUID.nameUUIDFromBytes((event.callId() + event.eventId() + policy).getBytes()).toString(), event.callId(), policy, severity, message, event.eventId(), List.of(event.eventId()), expected, observed, remediation, event.timestamp()); }
}
