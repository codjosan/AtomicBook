# AtomicBook

A deliberately unfinished, offline Java project for building a single-writer,
multi-reader matching and order-book snapshot engine. All prices, quantities,
instruments, traffic schedules and faults are synthetic. No live exchange,
market-data vendor, GPU, container, network service or cloud account is needed.

## Quick start

Requires **JDK 17+** (JDK 21 recommended), including javac. No Maven or Gradle
download is required. If JAVA_HOME is set, the scripts use that JDK.

Windows PowerShell (from the extracted AtomicBook directory):

    powershell -ExecutionPolicy Bypass -File .\scripts\build.ps1
    powershell -ExecutionPolicy Bypass -File .\scripts\test.ps1 baseline
    powershell -ExecutionPolicy Bypass -File .\scripts\test.ps1 all

Linux/macOS:

    sh scripts/build.sh
    sh scripts/test.sh baseline
    sh scripts/test.sh all

The baseline tests should pass immediately. The other suites intentionally fail
until the target implementations are written. Do not hide failures, remove
negative controls, alter oracle semantics, or mark unfinished tests as skipped.

Optional JUnit 5 adapter: place an existing
junit-platform-console-standalone.jar in lib/ (not included or automatically
downloaded), then run scripts/junit.ps1 or scripts/junit.sh. The standalone
Java test runner covers all tests without JUnit.

## What is supplied

- A deterministic, independent list-scan matching oracle with exact trade,
  resting-order, price-time and full checkpoint comparisons.
- Streaming synthetic tape, scenario timing, view checksums and replay oracle.
- Immutable book images, complete full-depth recovery state, and explicit
  disconnection/conflation semantics.
- Direct ByteBuffer storage, aligned fixed-length slots and VarHandle primitives.
- Deliberately broken publisher with deterministic tear/stall scheduling hooks.
- Lossy, duplicating, reordering bounded virtual-time channel and writer adapter.
- Recovery reader, model explorer, versioned publisher, indexed matching engine,
  latency histogram and replay harness interfaces with explicit implementation
  targets rather than fabricated results.
- Baseline and acceptance tests, including negative controls and small-matrix
  profiling checks.

Read SPECIFICATION.md for exact contracts; SESSIONS.md for the build sequence;
ACCEPTANCE.md for review commands and evidence. The supplied test suite is a
starting minimum: add new targeted and randomized cases.

## Source map

    src/main/java/atomicbook/
       Command, Trade, RestingOrder, Level, Execution
       MatchingEngine, ReferenceEngine, IndexedMatchingEngine
       BookImage, FullBook, MarketState, Digests, Tape, Scenario
       SnapshotPublisher, VersionedPublisher, DirectSlots, SlotLayout
       PublicationHook, Gate, BrokenPublication
       ProtocolMessage, ProtocolWriter, RecoveryReader, LossyChannel
       ProtocolRun, ProtocolHarness, ProtocolReport
       StateModel, InterleavingExplorer, SlotModel, RecoveryModel
       LatencyHistogram, ExactLatencyOracle, ReplayHarness, SequenceOracle
       BenchmarkConfig, BenchmarkReport, Main
    src/test/java/atomicbook/      offline tests
    src/junit/java/atomicbook/     optional JUnit 5 bridge
    scripts/                      local build, test, benchmark scripts

## Starter status

Reference logic and negative controls are executable. The optimized matching
engine, safe off-heap publisher, reader recovery algorithm, model transitions
and exhaustive search, histogram and benchmark are deliberately unfinished.
A green baseline does NOT establish correctness of the target engine.
