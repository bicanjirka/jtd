package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * The Vigil from its coming to its fall: six kinds of weakness light its candles twice, before and after its second phase
 * begins, its shield is broken, and it kneels in the last phase and stands up again.
 */
public final class VigilKeepsWatch extends PlayedBoss {

    public VigilKeepsWatch() {
        super(TickSpeed.NORMAL, 66, "boss templar", "");
        this.send(1);
        this.weaken(5);
        this.hurt(20, BodyArchetype.VIGIL, 0.66);
        this.weaken(24);
        this.wear(38, BodyArchetype.VIGIL, 0.02);
        this.hurt(42, BodyArchetype.VIGIL, 0.33);
        this.hurt(50, BodyArchetype.VIGIL, 0.19);
        this.fell(58, BodyArchetype.VIGIL);
    }

    /** Lays each of six kinds that weaken it on it, together, since it lights a candle only so often, and for longer than that takes. */
    private void weaken(double at) {
        int held = ticks(40);
        this.afflict(at, BodyArchetype.VIGIL, Effect.priority(held, DamageSink.none()));
        this.afflict(at, BodyArchetype.VIGIL, Effect.exposed(held, DamageSink.none()));
        this.afflict(at, BodyArchetype.VIGIL, Effect.withered(held, DamageSink.none()));
        this.afflict(at, BodyArchetype.VIGIL, Effect.aged(held, DamageSink.none()));
        this.afflict(at, BodyArchetype.VIGIL, Effect.vulnerable(1, held, DamageSink.none()));
        this.afflict(at, BodyArchetype.VIGIL, Effect.hex(EffectKind.DOOM, held, DamageSink.none()));
    }
}
