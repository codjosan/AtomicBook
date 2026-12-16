package atomicbook;

import java.util.List;

public record ExplorationResult(Status status, long states, long transitions,
                                int deepest, List<String> counterexample, String explanation) {
    public enum Status { SAFE_WITHIN_BOUND, VIOLATION, STATE_BUDGET_EXCEEDED }

    public ExplorationResult {
        counterexample = List.copyOf(counterexample);
        if (status == null || states < 0 || transitions < 0 || deepest < 0)
            throw new IllegalArgumentException();
        if (status == Status.VIOLATION && (explanation == null || explanation.isBlank()))
            throw new IllegalArgumentException("counterexample requires explanation");
    }
}
