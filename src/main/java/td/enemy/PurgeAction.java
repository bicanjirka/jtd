package td.enemy;

import td.effect.Cleanse;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.List;

/**
 * Lifts whole debuffs off its caster, as many as the phase of its fight says, and gives it an even share of
 * {@code heal} for each it did not find.
 *
 * @param byPhase how many it lifts in each phase, the first phase's first; the last holds for every phase after
 */
public record PurgeAction(List<Integer> byPhase, HealTemplate heal) implements RestoringAction {

    /** What it lifts, one at a time. */
    static final Cleanse LIFTS = Cleanse.strongestAffliction();

    public PurgeAction {
        byPhase = List.copyOf(byPhase);
        if (byPhase.isEmpty() || byPhase.stream().anyMatch(lifts -> lifts < 1)) {
            throw new IllegalArgumentException("A purge must lift something in every phase: " + byPhase);
        }
    }

    /** How many it lifts in {@code phase}, the first being 0. */
    int liftsIn(int phase) {
        return this.byPhase.get(Math.min(phase, this.byPhase.size() - 1));
    }

    @Override
    public EffectTarget target() {
        return new SelfTarget();
    }

    @Override
    public boolean appliesEffects() {
        return true;
    }

    /** What it says of itself. */
    TermText describe() {
        StringBuilder later = new StringBuilder();
        for (int phase = 1; phase < this.byPhase.size(); phase++) {
            later.append(", ").append(TermNumbers.number(this.byPhase.get(phase))).append(" from phase ")
                    .append(TermNumbers.number(phase + 1)).append(" on");
        }
        return TermText.of("lifts ").plus(LIFTS.describe()).plus(" from itself whole" + later + ", and shares out a ")
                .plus(EffectKind.HEAL).plus(" of ").plus(GivenEffectText.healOf(this.heal))
                .plus(" among them: it gains the part of each it does not find");
    }
}
