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
  public static void main(String[] args) {
    if (Arrays.asList(args).contains("--headless")) {
      HeadlessRunner.main(args);
      return;
    }
    SpringApplication.run(CallGuardApplication.class, args);
  }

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
    @PostMapping("/evaluate") Map<String,Object> evaluate(@RequestBody Map<String,Object> body){ return Map.of("status", "not_implemented", "message", "Independent online/offline parity evaluation is not available."); }
    @PostMapping("/generate-traces") Map<String,Object> generate(@RequestBody(required = false) Map<String,Object> body){ return store.generate(); }
    @GetMapping("/reports/accuracy") Map<String,Object> accuracy(){ return Map.of("status", "not_measured", "message", "No evaluation run has been recorded."); }
    @PostMapping("/benchmarks/run") Map<String,Object> benchmark(){ return store.benchmark(); }
    @GetMapping("/benchmarks") List<Map<String,Object>> benchmarks(){ return List.of(store.benchmark()); }
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE) SseEmitter stream(){ return store.stream(); }
  }

  static final class Store {
    private final Map<String,List<CallEvent>> traces = new ConcurrentHashMap<>();
    private final Map<String,PolicyConfig> policyMap = new LinkedHashMap<>();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final Instant started = Instant.now();
    private final Map<String,List<Violation>> sensitiveFindings = new ConcurrentHashMap<>();

    Store() {
      seedPolicies();
    }

    private void seedPolicies() {
      String[][] names = {{"P1","Identity verification","HIGH"},{"P2","Consent before content","HIGH"},{"P3","Do-not-call gate","CRITICAL"},{"P4","Calling hours","HIGH"},{"P5","Sensitive data shield","CRITICAL"},{"P6","Human escalation","HIGH"},{"P7","Side-effect idempotency","CRITICAL"},{"P8","Duration & silence","MEDIUM"},{"P9","Prohibited claims","MEDIUM"}};
      for (String[] row : names) policyMap.put(row[0], new PolicyConfig(row[0], row[1], true, Severity.valueOf(row[2]), new LinkedHashMap<>(), "Deterministic " + row[1] + " monitor."));
    }

    private CallEvent event(String id, long seq, Instant t, EventType type, Speaker speaker, Map<String,Object> payload) { return new CallEvent("evt_" + id + "_" + seq, id, seq, t, type, speaker, payload); }
    synchronized void ingest(CallEvent event) {
      List<Violation> sensitive = VerificationEngine.evaluate(List.of(event)).stream()
          .filter(violation -> "P5".equals(violation.policyId())).toList();
      if (!sensitive.isEmpty()) {
        sensitiveFindings.computeIfAbsent(event.callId(), ignored -> new CopyOnWriteArrayList<>()).addAll(sensitive);
      }
      CallEvent safe = sanitize(event);
      traces.computeIfAbsent(event.callId(), ignored -> new ArrayList<>()).add(safe);
      emit(safe);
    }
    List<CallEvent> events(String id) { return traces.getOrDefault(id, List.of()).stream().sorted(Comparator.comparingLong(CallEvent::sequenceNumber)).toList(); }
    List<Violation> violations(String id) {
      List<Violation> result = new ArrayList<>(VerificationEngine.evaluate(events(id)));
      result.addAll(sensitiveFindings.getOrDefault(id, List.of()));
      return List.copyOf(result);
    }
    List<Violation> allViolations() { return traces.keySet().stream().flatMap(id -> violations(id).stream()).toList(); }
    List<CallSummary> calls() { return traces.keySet().stream().sorted().map(this::call).toList(); }
    CallSummary call(String id) { List<CallEvent> list = events(id); List<Violation> vs = violations(id); String duration = list.size() < 2 ? "00:00" : String.format("%02d:%02d", Duration.between(list.get(0).timestamp(), list.get(list.size()-1).timestamp()).toMinutes(), Duration.between(list.get(0).timestamp(), list.get(list.size()-1).timestamp()).toSecondsPart()); return new CallSummary(id, vs.isEmpty() ? "NO FINDINGS" : "REVIEW", list.size(), vs.size(), duration); }
    List<PolicyConfig> policies() { return List.copyOf(policyMap.values()); }
    PolicyConfig updatePolicy(String id, PolicyConfig config) { policyMap.put(id, new PolicyConfig(id, config.name(), config.enabled(), config.severity(), config.parameters(), config.description())); return policyMap.get(id); }
    Map<String,Object> timeline(String id) { return Map.of("callId", id, "events", events(id), "violations", violations(id)); }
    Map<String,Object> summary() {
      int callCount = traces.size();
      int eventCount = traces.values().stream().mapToInt(List::size).sum();
      int findingCount = allViolations().size();
      Map<String,Object> result = new LinkedHashMap<>();
      result.put("callsEvaluated", callCount);
      result.put("eventsObserved", eventCount);
      result.put("violations", findingCount);
      result.put("complianceRate", callCount == 0 ? null : Math.max(0.0,
          100.0 * (callCount - traces.keySet().stream().filter(id -> !violations(id).isEmpty()).count()) / callCount));
      result.put("activeCalls", activeCallCount());
      result.put("performance", Map.of("status", "not_measured"));
      return result;
    }
    Map<String,Object> health() { return Map.of("status", "up", "uptimeSeconds", Duration.between(started, Instant.now()).toSeconds(), "storage", "in-memory", "activeCalls", activeCallCount()); }
    private long activeCallCount() { return traces.keySet().stream().filter(id -> events(id).stream().noneMatch(e -> e.type() == EventType.HANGUP)).count(); }
    Map<String,Object> generate() { return Map.of("status", "not_implemented", "message", "Trace generation is not available yet."); }
    Map<String,Object> benchmark() { return Map.of("status", "not_measured", "message", "No benchmark has been run."); }
    List<SseEmitter> emitters() { return emitters; }
    SseEmitter stream() { SseEmitter emitter = new SseEmitter(0L); emitters.add(emitter); emitter.onCompletion(() -> emitters.remove(emitter)); emitter.onTimeout(() -> emitters.remove(emitter)); try { emitter.send(SseEmitter.event().name("connected").data(Map.of("status", "connected"))); } catch (Exception ignored) {} return emitter; }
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
