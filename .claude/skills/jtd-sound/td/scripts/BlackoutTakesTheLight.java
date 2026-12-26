package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/** The Blackout from its coming to its fall over four Beacons: every lamp's signal, one cut and one lost with its lamp, and the light given back. */
public final class BlackoutTakesTheLight extends PlayedBoss {

    public BlackoutTakesTheLight() {
        super(TickSpeed.NORMAL, 72, "boss relay", "");
        this.build(Type.BEACON, 9, 3);
        this.build(Type.BEACON, 9, 6);
        this.build(Type.BEACON, 10, 4);
        this.build(Type.BEACON, 10, 9);
        this.send(1);
        this.afflict(21.7, BodyArchetype.BLACKOUT, Effect.freeze(ticks(1), DamageSink.none()));
        this.hurt(30, BodyArchetype.BLACKOUT, 0.74);
        this.hurt(40, BodyArchetype.BLACKOUT, 0.49);
        this.hurt(48, BodyArchetype.BLACKOUT, 0.24);
        this.fell(63, BodyArchetype.BLACKOUT);
    }
}
