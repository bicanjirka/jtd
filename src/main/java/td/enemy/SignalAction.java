package td.enemy;

import java.util.List;

/**
 * One signal of its caster, who keeps an arm for each of {@code arms}, what that arm's signal does. The arms signal in
 * turn; the caster loses the first as the second phase of its fight begins and one more with each after that, and a
 * turn passes over what it lost.
 */
public record SignalAction(List<AbilityAction> arms) implements AbilityAction {

    public SignalAction {
        arms = List.copyOf(arms);
        if (arms.isEmpty()) {
            throw new IllegalArgumentException("a signal is sent with at least one arm");
        }
    }

    /** The arm whose turn comes after that of {@code arm}, -1 for none yet, once {@code lost} are lost. */
    int after(int arm, int lost) {
        return arm + 1 < this.arms.size() ? Math.max(arm + 1, this.firstLeft(lost)) : this.firstLeft(lost);
    }

    /** The first of those left to it once {@code lost} are lost: it keeps its last. */
    int firstLeft(int lost) {
        return Math.min(lost, this.arms.size() - 1);
    }

    @Override
    public boolean signals() {
        return true;
    }

    @Override
    public boolean appliesEffects() {
        return this.arms.stream().anyMatch(AbilityAction::appliesEffects);
    }
}
