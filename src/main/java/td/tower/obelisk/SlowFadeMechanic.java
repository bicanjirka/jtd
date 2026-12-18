package td.tower.obelisk;

import td.effect.Effect;
import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

/** Slow Fade: the Toll this stone gives wears off slower once the enemy is out of every field. */
final class SlowFadeMechanic implements ObeliskMechanic {

    private static final int FADE_TICKS = Math.round(3 * TickRate.TICKS_PER_SECOND);

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withFadeTicks(FADE_TICKS);
    }

    @Override
    public TermText describe() {
        return TermText.of("outside the field, the ").plus(EffectKind.TOLL).plus(" this stone gives loses a stack every "
                + TermNumbers.seconds(FADE_TICKS / TickRate.TICKS_PER_SECOND) + ", from "
                + TermNumbers.seconds(Effect.FADE_STEP_TICKS / TickRate.TICKS_PER_SECOND));
    }
}
