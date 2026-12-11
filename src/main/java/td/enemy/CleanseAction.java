package td.enemy;

import td.effect.Cleanse;

/** Lifts what {@code lifts} names off the caster or off each ally near it; nothing happens to one that has none. */
public record CleanseAction(EffectTarget target, Cleanse lifts) implements RestoringAction, SignalArm {

    public CleanseAction {
        if (lifts.isEmpty()) {
            throw new IllegalArgumentException("A cleanse must lift something");
        }
    }

    /** It takes effects off rather than putting any on. */
    @Override
    public boolean appliesEffects() {
        return false;
    }
}
