package atomicbook;

import java.util.List;
import java.util.Optional;

/**
 * Finite abstraction: one reusable slot, two differently identifiable payload
 * words per version, one writer and two readers with independently interleaved
 * load/validate steps. Model version and payload separately. Sequentially
 * consistent abstract steps do not prove weak-memory behavior on a JVM.
 */
public final class SlotModel implements StateModel<SlotModel.State> {
    public enum Variant {
        CORRECT,
        OMIT_INVALIDATION,
        OMIT_SECOND_VERSION_CHECK,
        EARLY_COMMIT
    }

    public record Reader(int pc, int versionBefore, int first, int second,
                         int versionAfter, int acceptedVersion, int acceptedFirst,
                         int acceptedSecond) {
        static Reader empty() {
            return new Reader(0, -1, -1, -1, -1, -1, -1, -1);
        }
    }

    public record State(int writerPc, int writerGeneration, int version,
                        int payloadFirst, int payloadSecond, Reader firstReader,
                        Reader secondReader) {}

    private final Variant variant;
    private final int generations;

    public SlotModel(Variant variant, int generations) {
        if (generations < 2) throw new IllegalArgumentException();
        this.variant = java.util.Objects.requireNonNull(variant);
        this.generations = generations;
    }

    @Override public State initial() {
        return new State(0, 1, 0, 0, 0, Reader.empty(), Reader.empty());
    }

    @Override public List<Transition<State>> successors(State state) {
        throw new UnsupportedOperationException("slot writer/reader transitions and mutants");
    }

    @Override public Optional<String> violation(State state) {
        throw new UnsupportedOperationException("slot safety invariant");
    }
}
