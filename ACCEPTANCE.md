# Acceptance checklist

Run from project root on Windows; POSIX equivalents are in scripts/.

1. Build and reference baseline:

       powershell -ExecutionPolicy Bypass -File scripts/build.ps1
       powershell -ExecutionPolicy Bypass -File scripts/test.ps1 baseline

   Starter expected: 9 passing tests, including a deterministic negative
   control that detects a torn read. Reference runs are not optimized benchmarks.

2. Matching:

       powershell -ExecutionPolicy Bypass -File scripts/test.ps1 matching

   Fixed fixtures and 45,000 seeded events with exact Execution comparison,
   periodic full state comparison, final state and restore continuation.
   Inspect additional adversarial cases implemented during the session.

3. Publication and protocol:

       powershell -ExecutionPolicy Bypass -File scripts/test.ps1 publication
       powershell -ExecutionPolicy Bypass -File scripts/test.ps1 protocol

   Confirm two-reader parity, capacity wrap, exact skips, disconnect,
   deterministic writer and reader stalls, immutable retained payload,
   gap/lost tail/checkpoint tests, corrupt and stale state rejection, overflow,
   and fault simulation with 1/4/8 readers. Every commit must be audited.

4. Model and profiler:

       powershell -ExecutionPolicy Bypass -File scripts/test.ps1 model
       powershell -ExecutionPolicy Bypass -File scripts/test.ps1 profiler

   Generic graph shortest trace, all correct models safe within declared bounds,
   every broken mutant fails, model state budget distinct from safety; histogram
   p50/p90/p99/p99.9/p99.99/max and coordinated omission correction match oracle.
   Small six-run benchmark matrix validates counts, trades, rejects and hashes.

5. Full test gate:

       powershell -ExecutionPolicy Bypass -File scripts/test.ps1 all

   All tests pass without any unfinished target, disabled or skipped assertions.
   Starter deliberately fails non-baseline suites.

6. Full scaled run (after implementation):

       powershell -ExecutionPolicy Bypass -File scripts/matrix.ps1 5000000
       java -cp build/classes atomicbook.Main benchmark --events=5000000 --readers=8 --traffic=burst --stall-reader=7 --stall-nanos=5000000 --stall-every=10000
       java -cp build/classes atomicbook.Main protocol 100000 8
       java -cp build/classes atomicbook.Main model

   Matrix produces six cases with 32 instruments, correct count, actual
   latency distributions, zero torn frames, no deadlock, per-reader explicit
   accounting and exact writer/oracle final state. Repeat at least one seed
   and compare deterministic terminal state, trades and rejects. Do not
   require identical latency or conflation counts across real thread schedules.
   Protocol scale target: 100k events, 32 instruments, up to eight replicas,
   audited accepted states and zero final mismatch. Repeat with additional seeds.

7. Required report:
   - Raw command output and config for all six measured runs, wall time/throughput,
     JDK and machine context.
   - Per-reader skip/delivery/retry/disconnect and observed-frame error counts.
   - Raw percentile summaries; contrast paced steady vs burst; quantify stall effect.
   - Memory formula, slot allocation and maximum reorder/channel depth.
   - Model bounds, counts and concrete counterexample traces for named mutants.
   - Remaining assumptions and limits (especially weak memory and fault liveness).

No performance result is supplied by this starter; all scaled numbers must be
measured after completion on the desktop.
