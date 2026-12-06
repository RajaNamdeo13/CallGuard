package com.callguard;

import com.callguard.domain.Models.CallEvent;
import com.callguard.domain.Models.Violation;
import com.callguard.engine.VerificationEngine;
import com.callguard.evaluation.SyntheticTraceFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Runs finite synthetic evaluation and a reference-evaluator microbenchmark without starting HTTP. */
public final class HeadlessRunner {
    private static final int DEFAULT_CALLS = 1024;
    private static final int FULL_CALLS = 100_000;
    private static final int WARMUP_ROUNDS = 1;
    private static final int MEASUREMENT_ROUNDS = 3;
    private static final NumberFormat INTEGER = NumberFormat.getIntegerInstance(Locale.US);

    private HeadlessRunner() {}

    public static void main(String[] args) {
        int calls = List.of(args).contains("--full") ? FULL_CALLS : DEFAULT_CALLS;
        try {
            run(calls);
        } catch (Exception exception) {
            System.err.println("Headless evaluation failed: " + exception.getMessage());
            System.exit(1);
        }
    }

    static Map<String, Object> run(int callCount) throws IOException {
        List<CallEvent> sample = SyntheticTraceFactory.vulnerableSample();
        List<Violation> sampleFindings = VerificationEngine.evaluate(sample);
        List<List<CallEvent>> workload = SyntheticTraceFactory.compliantWorkload(callCount);
        List<Map<String, Object>> measuredRuns = measure(workload);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("evaluation", Map.of(
                "sampleEvents", sample.size(),
                "sampleViolations", sampleFindings.size(),
                "sampleFindings", sampleFindings.stream().map(HeadlessRunner::findingSummary).toList()));
        report.put("benchmark", Map.of(
                "engine", "whole-trace reference evaluator",
                "generator", "deterministic synthetic fixture factory",
                "callsPerRun", workload.size(),
                "eventsPerRun", workload.stream().mapToInt(List::size).sum(),
                "warmupRounds", WARMUP_ROUNDS,
                "measurementRounds", MEASUREMENT_ROUNDS,
                "runtime", runtimeDetails(),
                "runs", measuredRuns));

        Path reportDirectory = Path.of("reports");
        Files.createDirectories(reportDirectory);
        new ObjectMapper().writerWithDefaultPrettyPrinter()
                .writeValue(reportDirectory.resolve("report.json").toFile(), report);
        Files.writeString(reportDirectory.resolve("report.md"), markdown(report));

        System.out.println("Headless evaluation completed: events=" + sample.size()
                + ", findings=" + sampleFindings.size()
                + "; reference benchmark calls/run=" + INTEGER.format(callCount)
                + ", reports=reports/report.json,reports/report.md");
        return report;
    }

    private static List<Map<String, Object>> measure(List<List<CallEvent>> workload) {
        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            evaluateAll(workload);
        }
        List<Map<String, Object>> runs = new ArrayList<>();
        int eventCount = workload.stream().mapToInt(List::size).sum();
        for (int round = 1; round <= MEASUREMENT_ROUNDS; round++) {
            long heapBefore = usedHeap();
            long startedAt = System.nanoTime();
            List<Long> callLatencies = new ArrayList<>(workload.size());
            int violationCount = 0;
            for (List<CallEvent> trace : workload) {
                long callStartedAt = System.nanoTime();
                violationCount += VerificationEngine.evaluate(trace).size();
                callLatencies.add(System.nanoTime() - callStartedAt);
            }
            long elapsedNanos = System.nanoTime() - startedAt;
            long heapAfter = usedHeap();
            callLatencies.sort(Comparator.naturalOrder());

            Map<String, Object> run = new LinkedHashMap<>();
            run.put("round", round);
            run.put("elapsedNanos", format(elapsedNanos));
            run.put("eventsPerSecond", format(eventCount * 1_000_000_000L / Math.max(1, elapsedNanos)));
            run.put("callLatencyP50Nanos", format(percentile(callLatencies, 0.50)));
            run.put("callLatencyP95Nanos", format(percentile(callLatencies, 0.95)));
            run.put("callLatencyP99Nanos", format(percentile(callLatencies, 0.99)));
            run.put("violationsObserved", violationCount);
            run.put("heapUsedBytesBefore", format(heapBefore));
            run.put("heapUsedBytesAfter", format(heapAfter));
            runs.add(run);
        }
        return List.copyOf(runs);
    }

    private static void evaluateAll(List<List<CallEvent>> workload) {
        for (List<CallEvent> trace : workload) {
            VerificationEngine.evaluate(trace);
        }
    }

    private static long percentile(List<Long> sortedValues, double percentile) {
        int index = Math.max(0, (int) Math.ceil(percentile * sortedValues.size()) - 1);
        return sortedValues.get(index);
    }

    private static long usedHeap() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private static String format(long value) {
        return INTEGER.format(value);
    }

    private static Map<String, Object> findingSummary(Violation violation) {
        return Map.of(
                "policyId", violation.policyId(),
                "severity", violation.severity().name(),
                "triggerEventId", violation.triggerEventId(),
                "message", violation.message());
    }

    private static Map<String, Object> runtimeDetails() {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("javaVersion", System.getProperty("java.version"));
        details.put("operatingSystem", System.getProperty("os.name"));
        details.put("architecture", System.getProperty("os.arch"));
        details.put("availableProcessors", Runtime.getRuntime().availableProcessors());
        return details;
    }

    @SuppressWarnings("unchecked")
    private static String markdown(Map<String, Object> report) {
        Map<String, Object> evaluation = (Map<String, Object>) report.get("evaluation");
        Map<String, Object> benchmark = (Map<String, Object>) report.get("benchmark");
        Map<String, Object> runtime = (Map<String, Object>) benchmark.get("runtime");
        List<Map<String, Object>> runs = (List<Map<String, Object>>) benchmark.get("runs");
        StringBuilder text = new StringBuilder();
        text.append("# CallGuard measured reference run\n\n");
        text.append("The sample and benchmark values below were computed by this run. The benchmark measures only the whole-trace reference evaluator on a deterministic synthetic workload; it is not a production load test and does not measure an online monitor or cross-shard scaling.\n\n");
        text.append("## Sample evaluation\n\n");
        text.append("- Events evaluated: ").append(evaluation.get("sampleEvents")).append('\n');
        text.append("- Findings returned: ").append(evaluation.get("sampleViolations")).append('\n');
        text.append("- Finding details: ").append(evaluation.get("sampleFindings")).append("\n\n");
        text.append("## Benchmark environment and workload\n\n");
        text.append("- Evaluator: ").append(benchmark.get("engine")).append('\n');
        text.append("- Generator: ").append(benchmark.get("generator")).append('\n');
        text.append("- Calls per measured run: ").append(INTEGER.format(((Number) benchmark.get("callsPerRun")).longValue())).append('\n');
        text.append("- Events per measured run: ").append(INTEGER.format(((Number) benchmark.get("eventsPerRun")).longValue())).append('\n');
        text.append("- Warm-up rounds: ").append(benchmark.get("warmupRounds")).append('\n');
        text.append("- Measurement rounds: ").append(benchmark.get("measurementRounds")).append('\n');
        text.append("- Java: ").append(runtime.get("javaVersion")).append('\n');
        text.append("- Operating system / architecture: ").append(runtime.get("operatingSystem")).append(" / ").append(runtime.get("architecture")).append('\n');
        text.append("- Available processors reported by the runtime: ").append(runtime.get("availableProcessors")).append("\n\n");
        text.append("## Measured rounds\n\n");
        text.append("| Round | Events/second | Call latency p50 (ns) | p95 (ns) | p99 (ns) | Heap before (bytes) | Heap after (bytes) | Findings |\n");
        text.append("|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        for (Map<String, Object> run : runs) {
            text.append("| ").append(run.get("round"))
                    .append(" | ").append(run.get("eventsPerSecond"))
                    .append(" | ").append(run.get("callLatencyP50Nanos"))
                    .append(" | ").append(run.get("callLatencyP95Nanos"))
                    .append(" | ").append(run.get("callLatencyP99Nanos"))
                    .append(" | ").append(run.get("heapUsedBytesBefore"))
                    .append(" | ").append(run.get("heapUsedBytesAfter"))
                    .append(" | ").append(run.get("violationsObserved"))
                    .append(" |\n");
        }
        text.append("\nThis run records observed reference-evaluator measurements only. The generated workload is not ground truth for real-world detection quality.\n");
        return text.toString();
    }
}
