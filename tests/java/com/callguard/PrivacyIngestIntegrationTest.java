package com.callguard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.callguard.domain.Models.CallEvent;
import com.callguard.domain.Models.EventType;
import com.callguard.domain.Models.Speaker;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PrivacyIngestIntegrationTest {
  @Autowired private MockMvc mockMvc;

  @Test
  void detectsSensitiveInputBeforeMaskingAndNeverReturnsRawValue() throws Exception {
    String callId = "privacy-test-card";
    String rawCard = "4111111111111111";
    String request = """
        {
          "eventId": "privacy-test-event",
          "callId": "privacy-test-card",
          "sequenceNumber": 1,
          "timestamp": "2026-12-06T12:00:00Z",
          "type": "CUSTOMER_UTTERANCE",
          "speaker": "CUSTOMER",
          "payload": {"text": "The card number is 4111111111111111"}
        }
        """;

    String ingestResponse = mockMvc.perform(post("/api/events")
            .contentType(MediaType.APPLICATION_JSON)
            .content(request))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();
    String eventResponse = mockMvc.perform(get("/api/calls/{id}/events", callId))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();
    String violationResponse = mockMvc.perform(get("/api/calls/{id}/violations", callId))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();
    String timelineResponse = mockMvc.perform(get("/api/calls/{id}/timeline", callId))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();

    assertTrue(violationResponse.contains("\"policyId\":\"P5\""));
    assertTrue(violationResponse.contains("Potential card number detected: **** **** **** 1111"));
    assertTrue(eventResponse.contains("**** **** **** 1111"));
    assertFalse(ingestResponse.contains(rawCard));
    assertFalse(eventResponse.contains(rawCard));
    assertFalse(violationResponse.contains(rawCard));
    assertFalse(timelineResponse.contains(rawCard));
  }

  @Test
  void unimplementedGeneratorDoesNotReturnAFictionalCount() throws Exception {
    String response = mockMvc.perform(post("/api/generate-traces")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"count\": 50}"))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();

    assertTrue(response.contains("\"status\":\"not_implemented\""));
    assertFalse(response.contains("\"generated\""));
  }

  @Test
  void parityEndpointReportsUnavailableInsteadOfEquivalence() throws Exception {
    String response = mockMvc.perform(post("/api/evaluate")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isOk())
        .andReturn().getResponse().getContentAsString();

    assertTrue(response.contains("\"status\":\"not_implemented\""));
    assertFalse(response.contains("\"equivalent\""));
  }

  @Test
  void callWithoutFindingsIsNotReportedAsPassed() {
    CallGuardApplication.Store store = new CallGuardApplication.Store();
    store.ingest(new CallEvent("no-findings-start", "no-findings-call", 1,
        Instant.parse("2026-12-06T12:00:00Z"), EventType.CALL_STARTED, Speaker.SYSTEM, Map.of()));

    assertEquals("NO FINDINGS", store.call("no-findings-call").status());
  }

  @Test
  void healthCountsCallsWithoutHangupAsActive() {
    CallGuardApplication.Store store = new CallGuardApplication.Store();
    Instant timestamp = Instant.parse("2026-12-06T12:00:00Z");
    store.ingest(new CallEvent("closed-start", "closed-call", 1, timestamp,
        EventType.CALL_STARTED, Speaker.SYSTEM, Map.of()));
    store.ingest(new CallEvent("closed-end", "closed-call", 2, timestamp.plusSeconds(1),
        EventType.HANGUP, Speaker.SYSTEM, Map.of()));
    store.ingest(new CallEvent("open-start", "open-call", 1, timestamp,
        EventType.CALL_STARTED, Speaker.SYSTEM, Map.of()));

    assertEquals(1L, store.health().get("activeCalls"));
  }
}
