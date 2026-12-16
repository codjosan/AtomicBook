# Specification

## 1. Scope and identities

The writer owns one global sequence, starting at 1, across 32 independent
instruments. Every well-formed, contiguous command consumes one global sequence,
including an unknown cancel or duplicate order-id reject. Orders are identified
by (instrument, orderId); IDs may be reused after removal. Prices are positive
integer ticks and quantities are positive integral lots. No floating-point
matching arithmetic is allowed. All data are invented.

This engine publishes one instrument's top-D view after each global command.
The view's global sequence labels a precise cut of the market; it is not a
claim that a collection of independently polled instrument frames is one
market-wide atomic view. The recovery protocol provides a coherent full-market
checkpoint at a single global sequence. The candidate must not describe
instrument-level atomicity as cross-instrument atomicity.

## 2. Matching

ADD with a live duplicate ID is rejected. An ADD matches resting opposite-side
orders at best price first, then earliest priority, at the resting price.
A partially filled resting order retains priority. A taker's unfilled remainder
rests at its own limit. CANCEL removes the live order or returns UNKNOWN_ORDER.
REPLACE requires a live ID and the original side, removes the old order and
processes the new order at fresh time priority; even a same-price size reduction
loses priority by design. Wrong-side replacement returns WRONG_SIDE. No self
trade prevention, market orders, hidden orders, or real exchange rules.

After every event, bids descend, asks ascend, quantities and counts are positive,
and no crossed resting market exists. Top-depth truncation does not discard
full-depth order state. Missing/duplicate global sequences fail before mutation.
A checkpoint contains the full order set, priorities, and sequence; restoring
then replaying the same suffix must produce the same ordered trade list.

Implement the real indexed matcher independently of the list-scan oracle.
Use realistic complexity (order-id index, price-level index, FIFO per price);
demonstrate cancellation of head/middle/tail, partial fill, multiple levels,
reject semantics, restore validation and exact accounting. The supplied
positive quantity workload is deliberately bounded; document arithmetic
overflow behavior outside that workload.

## 3. Off-heap snapshot publication

Use a fixed-capacity direct-memory ring of fixed-size aligned slots. Implement
version-tagged slots or a seqlock. No reader/writer mutual-exclusion locks,
blocking writer waits for readers, or unbounded retained snapshot list.
Only one writer thread; register reader sessions before starting publication.
Each reader's poll is a bounded nonblocking attempt; RETRY is valid while a slot
is changing. Test both writer and reader stalls during a wrap. Returned image
must be immutable and independent of future overwrites. No torn sequence,
instrument, counts, prices, quantities, order counts or checksum.

Ring semantics: slot number (sequence - 1) % capacity; versions must distinguish
reuse, not just odd/even. Last-published high-water mark advances only after
commit. Readers must not trust a torn count to allocate memory or walk beyond
the slot. Validate bounds, copy payload, validate version/sequence again and
return only a stable frame. Explain the precise Java memory ordering and how
the correctness argument interacts with direct ByteBuffer view VarHandles,
including invalidation-before-write and payload-read-before-recheck. A
sequentially consistent model is not evidence of weak-memory correctness alone.

CONFLATE (default): if nextSequence is too old, advance to oldest retained
committed sequence; report exact skipped count on the delivered result. Never
silently skip retained data. DISCONNECT: terminal on overrun, count exactly
one disconnect, permit no further frames on that session. Registering a new
run/session is explicit. EMPTY/RETRY do not advance cursor. Writer may progress
independently of any reader. Report allocated ring bytes, retries, skipped
frames, delivered frames and disconnects. Close resources explicitly and
document direct-memory lifecycle; do not claim guaranteed immediate native
deallocation using only standard Java.

## 4. Incremental/checkpoint protocol

The writer sends sequence-tagged command incrementals and the affected image
checksum, checkpoint replies and heartbeat watermarks. A deterministic bounded
channel can drop, duplicate, reorder or overflow messages, including requests
and replies. Faults may continue forever, so liveness is conditional on eventual
delivery, not unconditional. After the defined fault phase, enable a reliable
drain and retry until terminal equality or a deadline.

Reader keeps a bounded reorder buffer, explicit highest accepted global sequence,
recovery state, request generation and retry deadline. Duplicate or stale
incrementals never reapply; future messages never mutate until contiguous.
Messages for another reader and invalid checksums must not commit state. Reject
bad-checksum, stale, inconsistent or wrong-request checkpoints without rollback.
Validate a received checkpoint before replacing local state. Install the
checkpoint atomically, discard older buffered messages and replay the contiguous
suffix. Lost final incremental must be detectable via repeated watermark.
Handle retransmitted requests, duplicate responses and stale snapshots; counters
must not double count. Describe recovery policy for reordered requests and
buffer overflow and explain convergence.

Audit the full book at every COMMITTED sequence (incremental application or
checkpoint installation), including intermediate commits in buffered replay.
It is logically impossible to observe every lost intermediate state after
jumping to a newer checkpoint; report missed sequences separately, and never
claim all sequences were delivered. For small cases compare complete
MarketState to independent writer oracle; scaled runs may compare full-state
digests per committed sequence with sampled structural comparisons. Retain
compact hashes (use cached per-instrument full-book hashes) rather than storing
millions of complete market states. Require exact final state equality and
monotonic committed sequence after reliable drain.

## 5. Bounded model checker

Write a generic exhaustive BFS with structural state deduplication, shortest
counterexample trace, explicit depth and state bounds, and truthful incomplete
status on state-budget exhaustion. Model one repeatedly overwritten slot,
writer version/payload/commit steps, two independently stepped readers, and
reader acceptance invariant. Model the recovery protocol with finite network
and buffer, payload identity, packet drop/duplicate/reordering, stale checkpoint,
and conditional recovery. Include the supplied named broken mutants and
provide reproducible shortest traces for each.

Report bounds, explored states/transitions, elapsed time and invariants. A
bounded safety result is NOT an unbounded proof, not a liveness proof under
permanent packet loss, and not a Java memory-model proof. Complement it with
real-thread hook-controlled tests and stress.

## 6. Replay and latency

Replay 5,000,000 commands for each combination of 32 instruments, 1/4/8
readers and steady/burst traffic (six measured runs). Warmup is separate from
measurement and resets state. Default steady arrivals are 2us apart. Default
burst arrivals are 100ns apart for blocks of 2,000 events followed by 9ms
pause. Default publisher ring size is 1,024 and depth 10. Run a smaller
configuration first. Hardware and OS scheduling determine throughput; report
measured numbers, not an invented universal threshold. Optimize against your
own baseline and explain trade-offs. Include an explicit slow-reader run.

Use System.nanoTime for durations. The offered schedule is independent of
completion time. Precompute expected checksums and exclude oracle preparation
from timed run. Record per-event service latency and intended-arrival-to-
publication latency, with scheduled time assigned independently of writer
completion even when backlogged. The latter captures coordinated omission
without compensating twice. Separately implement conventional correction for
closed-loop diagnostic samples (record observed and synthetic omitted samples)
and compare it to exact oracle.

Histograms must have bounded memory, explicit overflow count and real maximum,
documented bucket precision, nearest-rank percentile semantics (or equivalent
bounded approximation), and merge independent reader histograms correctly.
Report count, p50/p90/p99/p99.9/p99.99/max in ns, event/s, writer lag, reader
observation latency and skip/retry/disconnect accounting. Reader observation
latency applies only to delivered frames; skipped frames remain explicit
rather than being counted as zero-latency reads. For unpaced runs intended
timestamps should represent a documented offered schedule (all at t0 or
configured virtual schedule clamped so future arrivals do not create negative
latency). Never label a closed-loop service histogram as end-to-end latency.

Check every writer image against independent oracle and every observed reader
frame against the same sequence-indexed oracle, plus final full-state checksum,
trade/reject totals and per-reader accounting. In CONFLATE mode with readers
drained, delivered + skipped = 5M per reader, final nextSequence = 5M+1,
zero corrupt/torn reads. Reader checksum counts are not expected to be identical
if different sequences were skipped. Thread failures must propagate out of
harness and runs must have bounded completion deadlines.

Performance numbers are meaningful only with machine/JDK/GC, scenario, warmup,
pacing, depth, capacity, seed and reader count reported. Provide raw reports
for all six runs and compare steady versus burst with actual evidence.
