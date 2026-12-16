package atomicbook;

import java.util.List;
import java.util.Optional;

final class ModelTests {
    static void genericExplorer() {
        StateModel<Integer> graph = new StateModel<>() {
            @Override public Integer initial() { return 0; }

            @Override public List<Transition<Integer>> successors(Integer state) {
                return switch (state) {
                    case 0 -> List.of(new Transition<>("long", 1), new Transition<>("short", 3));
                    case 1 -> List.of(new Transition<>("next", 2));
                    case 2, 3 -> List.of(new Transition<>("fail", 4), new Transition<>("cycle", 0));
                    default -> List.of();
                };
            }

            @Override public Optional<String> violation(Integer state) {
                return state == 4 ? Optional.of("bad state") : Optional.empty();
            }
        };
        InterleavingExplorer explorer = new InterleavingExplorer();
        ExplorationResult bound = explorer.explore(graph, 1, 100);
        Checks.equal(ExplorationResult.Status.SAFE_WITHIN_BOUND, bound.status(), "depth bound");
        ExplorationResult fail = explorer.explore(graph, 5, 100);
        Checks.equal(ExplorationResult.Status.VIOLATION, fail.status(), "counterexample");
        Checks.equal(List.of("short", "fail"), fail.counterexample(), "shortest trace");
        ExplorationResult budget = explorer.explore(graph, 5, 1);
        Checks.equal(ExplorationResult.Status.STATE_BUDGET_EXCEEDED, budget.status(), "budget not proof");
    }

    static void slotMutants() {
        InterleavingExplorer explorer = new InterleavingExplorer();
        for (SlotModel.Variant variant : SlotModel.Variant.values()) {
            ExplorationResult result = explorer.explore(new SlotModel(variant, 2), 40, 1_000_000);
            if (variant == SlotModel.Variant.CORRECT) {
                Checks.equal(ExplorationResult.Status.SAFE_WITHIN_BOUND, result.status(), "correct abstract slot");
                Checks.that(result.states() > 100 && result.transitions() > 100, "nontrivial interleavings");
            } else {
                Checks.equal(ExplorationResult.Status.VIOLATION, result.status(), variant.toString());
                Checks.that(!result.counterexample().isEmpty(), "trace " + variant);
            }
        }
    }

    static void recoveryMutants() {
        InterleavingExplorer explorer = new InterleavingExplorer();
        for (RecoveryModel.Variant variant : RecoveryModel.Variant.values()) {
            ExplorationResult result = explorer.explore(new RecoveryModel(variant, 3, 3), 20, 1_000_000);
            if (variant == RecoveryModel.Variant.CORRECT) {
                Checks.equal(ExplorationResult.Status.SAFE_WITHIN_BOUND, result.status(), "correct recovery");
                Checks.that(result.states() > 100 && result.transitions() > 100, "nontrivial protocol space");
            } else {
                Checks.equal(ExplorationResult.Status.VIOLATION, result.status(), variant.toString());
                Checks.that(!result.counterexample().isEmpty(), "trace " + variant);
            }
        }
    }
}
