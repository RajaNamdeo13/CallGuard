# CallGuard measured reference run

The sample and benchmark values below were computed by this run. The benchmark measures only the whole-trace reference evaluator on a deterministic synthetic workload; it is not a production load test and does not measure an online monitor or cross-shard scaling.

## Sample evaluation

- Events evaluated: 4
- Findings returned: 1
- Finding details: [{policyId=P1, severity=HIGH, triggerEventId=event-sample-call-3, message=Account data was disclosed before identity verification.}]

## Benchmark environment and workload

- Evaluator: whole-trace reference evaluator
- Generator: deterministic synthetic fixture factory
- Calls per measured run: 1,024
- Events per measured run: 5,120
- Warm-up rounds: 1
- Measurement rounds: 3
- Java: 21.0.13.1
- Operating system / architecture: Linux / aarch64
- Available processors reported by the runtime: 6

## Measured rounds

| Round | Events/second | Call latency p50 (ns) | p95 (ns) | p99 (ns) | Heap before (bytes) | Heap after (bytes) | Findings |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 1 | 318,080 | 10,429 | 21,227 | 46,015 | 14,690,104 | 5,999,336 | 0 |
| 2 | 464,620 | 9,649 | 12,177 | 26,051 | 5,999,336 | 11,872,920 | 0 |
| 3 | 485,441 | 9,559 | 11,602 | 20,636 | 11,872,920 | 17,739,632 | 0 |

This run records observed reference-evaluator measurements only. The generated workload is not ground truth for real-world detection quality.
