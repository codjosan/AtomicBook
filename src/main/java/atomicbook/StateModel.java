package atomicbook;

import java.util.List;
import java.util.Optional;

/** Immutable model states require structural equals/hashCode. */
public interface StateModel<S> {
    record Transition<S>(String operation, S target) {
        public Transition {
            if (operation == null || operation.isBlank() || target == null)
                throw new IllegalArgumentException();
        }
    }

    S initial();
    List<Transition<S>> successors(S state);

    /** Return failure explanation, not merely a boolean. */
    Optional<String> violation(S state);
}
