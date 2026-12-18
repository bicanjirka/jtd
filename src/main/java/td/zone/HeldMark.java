package td.zone;

import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;

/** A mark a ground holds on whatever stands on it, gone soon after it steps off. */
enum HeldMark {
    WITHER(EffectKind.WITHERED, Effect::withered),
    DEAD_ZONE(EffectKind.DEAD_ZONE, Effect::deadZone);

    /** Each pulse holds it this long, so the next pulse lands before it lapses even on an enemy it holds less. */
    private static final int HOLD_TICKS = 2 * ZoneRoster.PULSE_TICKS;

    private final EffectKind kind;
    private final Hold hold;

    HeldMark(EffectKind kind, Hold hold) {
        this.kind = kind;
        this.hold = hold;
    }

    EffectKind kind() {
        return this.kind;
    }

    Effect heldOn(DamageSink sink) {
        return this.hold.of(HOLD_TICKS, sink);
    }

    @FunctionalInterface
    private interface Hold {
        Effect of(int holdTicks, DamageSink sink);
    }
}
