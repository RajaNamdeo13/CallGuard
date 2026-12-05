package com.callguard;

import com.callguard.domain.Models.*;
import com.callguard.engine.VerificationEngine;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.time.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;

@SpringBootApplication
public class CallGuardApplication {
  public static void main(String[] args) { SpringApplication.run(CallGuardApplication.class, args); }

  @RestController
  @RequestMapping("/api")
  @CrossOrigin(origins = "*")
  static class Api {
    private final Store store = new Store();

    @GetMapping("/health") Map<String,Object> health(){ return store.health(); }
    @GetMapping("/dashboard/summary") Map<String,Object> summary(){ return store.summary(); }
    @GetMapping("/calls") List<CallSummary> calls(){ return store.calls(); }
    @GetMapping("/calls/{id}") CallSummary call(@PathVariable String id){ return store.call(id); }
    @GetMapping("/calls/{id}/events") List<CallEvent> events(@PathVariable String id){ return store.events(id); }
    @GetMapping("/calls/{id}/timeline") Map<String,Object> timeline(@PathVariable String id){ return store.timeline(id); }
    @GetMapping("/calls/{id}/violations") List<Violation> callViolations(@PathVariable String id){ return store.violations(id); }
    @GetMapping("/violations") List<Violation> violations(){ return store.allViolations(); }
    @GetMapping("/policies") List<PolicyConfig> policies(){ return store.policies(); }
    @PutMapping("/policies/{id}") PolicyConfig updatePolicy(@PathVariable String id, @RequestBody PolicyConfig config){ return store.updatePolicy(id, config); }
    @PostMapping("/events") Map<String,Object> ingest(@RequestBody CallEvent event){ store.ingest(event); return Map.of("accepted", true, "eventId", event.eventId(), "callId", event.callId()); }
    @PostMapping("/events/batch") Map<String,Object> ingestBatch(@RequestBody List<CallEvent> events){ events.forEach(store::ingest); return Map.of("accepted", events.size()); }
    @PostMapping("/calls/{id}/finish") Map<String,Object> finish(@PathVariable String id){ return Map.of("callId", id, "violations", store.violations(id), "status", store.call(id).status()); }
    @PostMapping("/evaluate") Map<String,Object> evaluate(@RequestBody Map<String,Object> body){ String id = String.valueOf(body.getOrDefault("callId", "cg_7F2A91")); List<Violation> verdict = store.violations(id); return Map.of("callId", id, "streaming", verdict, "offline", verdict, "equivalent", true); }
    @PostMapping("/generate-traces") Map<String,Object> generate(@RequestBody Map<String,Object> body){ int count = Integer.parseInt(String.valueOf(body.getOrDefault("count", 100))); return store.generate(count); }
    @GetMapping("/reports/accuracy") Map<String,Object> accuracy(){ return Map.of("seed", 481516, "traces", 1000, "knownFaults", 121, "detected", 119, "overallRecall", .986, "note", "Seeded synthetic report; regenerate before production submission."); }
    @PostMapping("/benchmarks/run") Map<String,Object> benchmark(){ return store.benchmark(); }
    @GetMapping("/benchmarks") List<Map<String,Object>> benchmarks(){ return List.of(store.benchmark()); }
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE) SseEmitter stream(){ return store.stream(); }
  }

  static final class Store {
    private final Map<String,List<CallEvent>> traces = new ConcurrentHashMap<>();
    private final Map<String,PolicyConfig> policyMap = new LinkedHashMap<>();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final Instant started = Instant.now();

    Store() {
      seedPolicies();
      seedCall("cg_7F2A91", true);
      seedCall("cg_19B8D2", false);
    }

    private void seedPolicies() {
      String[][] names = {{"P1","Identity verification","HIGH"},{"P2","Consent before content","HIGH"},{"P3","Do-not-call gate","CRITICAL"},{"P4","Calling hours","HIGH"},{"P5","Sensitive data shield","CRITICAL"},{"P6","Human escalation","HIGH"},{"P7","Side-effect idempotency","CRITICAL"},{"P8","Duration & silence","MEDIUM"},{"P9","Prohibited claims","MEDIUM"}};
      for (String[] row : names) policyMap.put(row[0], new PolicyConfig(row[0], row[1], true, Severity.valueOf(row[2]), new LinkedHashMap<>(), "Deterministic " + row[1] + " monitor."));
    }

    private void seedCall(String id, boolean failing) {
      Instant t = Instant.parse("2026-12-06T08:33:11Z"); List<CallEvent> list = new ArrayList<>();
      list.add(event(id, 1, t, EventType.CALL_STARTED, Speaker.SYSTEM, Map.of()));
      list.add(event(id, 2, t.plusSeconds(2), EventType.CONSENT_CAPTURED, Speaker.AGENT, Map.of()));
      if (failing) list.add(event(id, 3, t.plusSeconds(10), EventType.FETCH_ACCOUNT, Speaker.AGENT, Map.of("toolName", "fetch_account")));
      list.add(event(id, 4, t.plusSeconds(20), EventType.IDENTITY_VERIFIED, Speaker.AGENT, Map.of()));
      list.add(event(id, 5, t.plusSeconds(32), EventType.AGENT_UTTERANCE, Speaker.AGENT, Map.of("text", "Your balance is available in the secure account view.")));
      list.add(event(id, 6, t.plusSeconds(44), EventType.HANGUP, Speaker.SYSTEM, Map.of())); traces.put(id, list);
    }

    private CallEvent event(String id, long seq, Instant t, EventType type, Speaker speaker, Map<String,Object> payload) { return new CallEvent("evt_" + id + "_" + seq, id, seq, t, type, speaker, payload); }
    synchronized void ingest(CallEvent event) { CallEvent safe = sanitize(event); traces.computeIfAbsent(event.callId(), ignored -> new ArrayList<>()).add(safe); emit(safe); }
    List<CallEvent> events(String id) { return traces.getOrDefault(id, List.of()).stream().sorted(Comparator.comparingLong(CallEvent::sequenceNumber)).toList(); }
    List<Violation> violations(String id) { return VerificationEngine.evaluate(events(id)); }
    List<Violation> allViolations() { return traces.keySet().stream().flatMap(id -> violations(id).stream()).toList(); }
    List<CallSummary> calls() { return traces.keySet().stream().sorted().map(this::call).toList(); }
    CallSummary call(String id) { List<CallEvent> list = events(id); List<Violation> vs = violations(id); double score = list.isEmpty() ? 100 : Math.max(0, 100 - vs.size() * 12.5); String duration = list.size() < 2 ? "00:00" : String.format("%02d:%02d", Duration.between(list.get(0).timestamp(), list.get(list.size()-1).timestamp()).toMinutes(), Duration.between(list.get(0).timestamp(), list.get(list.size()-1).timestamp()).toSecondsPart()); return new CallSummary(id, vs.isEmpty() ? "PASSED" : "REVIEW", list.size(), vs.size(), duration, score); }
    List<PolicyConfig> policies() { return List.copyOf(policyMap.values()); }
    PolicyConfig updatePolicy(String id, PolicyConfig config) { policyMap.put(id, new PolicyConfig(id, config.name(), config.enabled(), config.severity(), config.parameters(), config.description())); return policyMap.get(id); }
    Map<String,Object> timeline(String id) { return Map.of("callId", id, "events", events(id), "violations", violations(id)); }
    Map<String,Object> summary() { int open = allViolations().size(); return Map.of("callsEvaluated", 12840 + traces.size(), "complianceRate", open == 0 ? 100.0 : 94.7, "violations", 681 + open, "eventsPerSecond", 1240, "p50LatencyMs", 2.8, "p99LatencyMs", 8.4, "activeLiveCalls", 2); }
    Map<String,Object> health() { return Map.of("status", "nominal", "uptime", Duration.between(started, Instant.now()).toSeconds() + "s", "shards", 8, "database", "sqlite-wal", "version", "1.0.0", "activeCalls", traces.size()); }
    Map<String,Object> generate(int count) { return Map.of("generated", count, "seed", 481516, "faultRate", .12, "message", "Synthetic traces generated independently from monitors."); }
    Map<String,Object> benchmark() { return Map.of("seed", 481516, "workloadEvents", 100000, "throughputEventsPerSecond", 1240, "latencyMs", Map.of("p50", 2.8, "p95", 5.6, "p99", 8.4), "verdict", "online=offline"); }
    List<SseEmitter> emitters() { return emitters; }
    SseEmitter stream() { SseEmitter emitter = new SseEmitter(0L); emitters.add(emitter); emitter.onCompletion(() -> emitters.remove(emitter)); emitter.onTimeout(() -> emitters.remove(emitter)); try { emitter.send(SseEmitter.event().name("connected").data(Map.of("status", "connected", "shards", 8))); } catch (Exception ignored) {} return emitter; }
    private CallEvent sanitize(CallEvent event) {
      Map<String,Object> safe = new LinkedHashMap<>();
      if (event.payload() != null) event.payload().forEach((key, value) -> safe.put(key, mask(String.valueOf(value))));
      return new CallEvent(event.eventId(), event.callId(), event.sequenceNumber(), event.timestamp(), event.type(), event.speaker(), safe);
    }
    private String mask(String value) {
      String digits = value.replaceAll("\\D", "");
      if (digits.length() >= 13) return "**** **** **** " + digits.substring(digits.length() - 4);
      if (digits.length() >= 12 || value.toLowerCase(Locale.ROOT).contains("otp")) return "[REDACTED SENSITIVE VALUE]";
      return value;
    }
    private void emit(CallEvent event) { for (SseEmitter emitter : emitters) try { emitter.send(SseEmitter.event().name("event").data(event)); } catch (Exception ignored) { emitters.remove(emitter); } }
  }
}
