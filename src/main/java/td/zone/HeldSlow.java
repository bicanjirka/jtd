package td.zone;

import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;

/** A slow a zone's pulse holds on what stands in it. */
enum HeldSlow {
    TARRED(EffectKind.TARRED, Effect::tarred),
    CHILL(EffectKind.CHILL, Effect::chill);

    private final EffectKind kind;
    private final Hold hold;

    HeldSlow(EffectKind kind, Hold hold) {
        this.kind = kind;
        this.hold = hold;
    }

    EffectKind kind() {
        return this.kind;
    }

    Effect heldAt(ZonePulse.Slow slow, DamageSink sink) {
        return this.hold.of(slow.strength(), slow.holdTicks(), sink);
    }

    @FunctionalInterface
    private interface Hold {
        Effect of(float strength, int holdTicks, DamageSink sink);
    }
}
