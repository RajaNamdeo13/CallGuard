package com.callguard.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class Models {
    private Models() {}
    public enum EventType { CALL_STARTED, AGENT_UTTERANCE, CUSTOMER_UTTERANCE, CONSENT_CAPTURED, IDENTITY_VERIFIED, FETCH_ACCOUNT, TOOL_CALL, CUSTOMER_REQUESTED_HUMAN, TRANSFER_COMPLETED, DNC_CHECK_PASSED, OUTBOUND_DIAL, SILENCE_STARTED, SILENCE_ENDED, HANGUP }
    public enum Speaker { AGENT, CUSTOMER, SYSTEM }
    public enum Severity { LOW, MEDIUM, HIGH, CRITICAL }
    public record CallEvent(String eventId, String callId, long sequenceNumber, Instant timestamp, EventType type, Speaker speaker, Map<String,Object> payload) {}
    public record Violation(String violationId, String callId, String policyId, Severity severity, String message, String triggerEventId, List<String> relatedEventIds, String expected, String observed, String remediation, Instant detectedAt) {}
    public record PolicyConfig(String policyId, String name, boolean enabled, Severity severity, Map<String,Object> parameters, String description) {}
    public record CallSummary(String callId, String status, int events, int violations, String duration, double complianceScore) {}
}
