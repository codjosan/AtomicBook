package atomicbook;

/**
 * SESSION 3/4 target: exhaustive bounded BFS with deduplication and shortest
 * counterexample traces. Check the initial state and every reachable state
 * at depth <= bound. Never report safe if state budget was exceeded.
 */
public final class InterleavingExplorer {
    public <S> ExplorationResult explore(StateModel<S> model, int maxDepth, long maxStates) {
        if (maxDepth < 0 || maxStates < 1) throw new IllegalArgumentException();
        throw new UnsupportedOperationException("model-checking explorer");
    }
}
