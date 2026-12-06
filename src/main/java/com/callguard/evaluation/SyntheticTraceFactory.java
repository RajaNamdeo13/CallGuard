package com.callguard.evaluation;

import com.callguard.domain.Models.CallEvent;
import com.callguard.domain.Models.EventType;
import com.callguard.domain.Models.Speaker;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Builds deterministic synthetic traces without depending on evaluator or monitor logic. */
public final class SyntheticTraceFactory {
    private static final Instant BASE_TIME = Instant.parse("2025-01-01T10:00:00Z");

    private SyntheticTraceFactory() {}

    /** Returns a synthetic trace that deliberately fetches an account before identity verification. */
    public static List<CallEvent> vulnerableSample() {
        String callId = "sample-call";
        return List.of(
                event(callId, 1, EventType.CALL_STARTED, Speaker.SYSTEM),
                event(callId, 2, EventType.CONSENT_CAPTURED, Speaker.CUSTOMER),
                event(callId, 3, EventType.FETCH_ACCOUNT, Speaker.AGENT),
                event(callId, 4, EventType.HANGUP, Speaker.SYSTEM));
    }

    /** Creates compliant, deterministic traces for measuring the reference evaluator. */
    public static List<List<CallEvent>> compliantWorkload(int callCount) {
        if (callCount < 1) {
            throw new IllegalArgumentException("callCount must be positive");
        }
        List<List<CallEvent>> calls = new ArrayList<>(callCount);
        for (int index = 0; index < callCount; index++) {
            String callId = "bench-call-" + index;
            calls.add(List.of(
                    event(callId, 1, EventType.CALL_STARTED, Speaker.SYSTEM),
                    event(callId, 2, EventType.CONSENT_CAPTURED, Speaker.CUSTOMER),
                    event(callId, 3, EventType.IDENTITY_VERIFIED, Speaker.CUSTOMER),
                    event(callId, 4, EventType.FETCH_ACCOUNT, Speaker.AGENT),
                    event(callId, 5, EventType.HANGUP, Speaker.SYSTEM)));
        }
        return List.copyOf(calls);
    }

    private static CallEvent event(String callId, long sequence, EventType type, Speaker speaker) {
        String eventId = "event-" + callId + "-" + sequence;
        return new CallEvent(eventId, callId, sequence, BASE_TIME.plusSeconds(sequence), type, speaker, Map.of());
    }
}
