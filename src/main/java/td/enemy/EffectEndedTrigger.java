package td.enemy;

import td.effect.EffectKind;

/** Fires every time {@code kind} leaves this mob, run out or taken off. */
public record EffectEndedTrigger(EffectKind kind) implements AbilityTrigger {

    @Override
    public Occasion occasion() {
        return Occasion.EVENT;
    }
}
