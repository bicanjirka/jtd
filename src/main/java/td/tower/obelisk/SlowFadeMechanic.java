package td.tower.obelisk;

import td.effect.Effect;
import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

/**
 * Slow Fade: once this stone has given an enemy Toll, all of that enemy's Toll wears off slower out of every field,
 * whatever adds to it, until it is gone.
 */
final class SlowFadeMechanic implements ObeliskMechanic {

    private static final int FADE_TICKS = Math.round(3 * TickRate.TICKS_PER_SECOND);

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withFadeTicks(FADE_TICKS);
    }

    @Override
    public TermText describe() {
        return TermText.of("once this stone has given an enemy ").plus(EffectKind.TOLL)
                .plus(", all its ").plus(EffectKind.TOLL).plus(", whatever adds to it, loses a stack every "
                        + TermNumbers.seconds(FADE_TICKS / TickRate.TICKS_PER_SECOND) + " out of every field, from "
                        + TermNumbers.seconds(Effect.FADE_STEP_TICKS / TickRate.TICKS_PER_SECOND) + ", until it is gone");
    }
}
