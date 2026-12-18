package td.enemy;

import td.term.TermText;
import td.world.LoadedLevel;

import java.util.List;
import java.util.OptionalInt;

/**
 * Signals of its enemy, who keeps an arm for each of {@code arms}, what that arm's signal does. The arms signal in turn,
 * one each time it is set off; the enemy loses the first as the second phase of its fight begins and one more with each
 * after that, and a turn passes over what it lost.
 */
public record SignalRule(List<SignalArm> arms) implements CastMechanic {

    public SignalRule {
        arms = List.copyOf(arms);
        if (arms.isEmpty()) {
            throw new IllegalArgumentException("a signal is sent with at least one arm");
        }
    }

    /** The arm whose turn comes after that of {@code arm}, which is empty before the first, once {@code lost} are lost. */
    int after(OptionalInt arm, int lost) {
        int next = arm.isEmpty() ? 0 : arm.getAsInt() + 1;
        return next < this.arms.size() ? Math.max(next, this.firstLeft(lost)) : this.firstLeft(lost);
    }

    /** The first of those left to it once {@code lost} are lost: it keeps its last. */
    int firstLeft(int lost) {
        return Math.min(lost, this.arms.size() - 1);
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobSignals(this);
    }

    /** What an arm does shows as released for itself. */
    @Override
    public boolean cast(MobAbilityContext cast) {
        cast.caster().mechanics().find(MobSignals.class).ifPresent(signals -> signals.send(cast));
        return false;
    }

    @Override
    public void calledFor(DefinedEnemyMob caster) {
        caster.mechanics().find(MobSignals.class).ifPresent(MobSignals::takeTurn);
    }

    @Override
    public CastFamily family() {
        return CastFamily.BOON;
    }

    @Override
    public boolean appliesEffects() {
        return this.arms.stream().anyMatch(AbilityAction::appliesEffects);
    }

    @Override
    public TermText says(AbilityText.Words words) {
        return this.arms.stream().map(AbilityText::of).reduce(TermText.of("signals with one of its lamps after another, the first of"
                + " which it loses as phase 2 begins and one more as each later phase does"), (said, arm) -> said.plus("; ").plus(arm));
    }
}
