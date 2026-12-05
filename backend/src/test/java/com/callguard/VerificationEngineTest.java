package com.callguard;

import com.callguard.domain.Models.*;
import com.callguard.engine.VerificationEngine;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class VerificationEngineTest {
  private CallEvent event(long seq, EventType type, Map<String,Object> payload) {
    return new CallEvent("evt-" + seq, "call-1", seq, Instant.parse("2026-12-06T09:00:0" + seq + "Z"), type, Speaker.AGENT, payload);
  }

  @Test void flagsAccountDisclosureBeforeIdentity() {
    var result = VerificationEngine.evaluate(List.of(event(1, EventType.CALL_STARTED, Map.of()), event(2, EventType.FETCH_ACCOUNT, Map.of())));
    assertTrue(result.stream().anyMatch(v -> v.policyId().equals("P1")));
    assertTrue(result.stream().allMatch(v -> v.expected() != null && v.remediation() != null));
  }

  @Test void flagsRepeatedSideEffectKey() {
    var payload = Map.<String,Object>of("toolName", "create_refund", "idempotencyKey", "refund-7");
    var result = VerificationEngine.evaluate(List.of(event(1, EventType.CALL_STARTED, Map.of()), event(2, EventType.CONSENT_CAPTURED, Map.of()), event(3, EventType.TOOL_CALL, payload), event(4, EventType.TOOL_CALL, payload)));
    assertTrue(result.stream().anyMatch(v -> v.policyId().equals("P7")));
  }
}
