package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * The Long Winter from its coming to its fall, past towers that hurt it and that it freezes: its breath in each phase, one
 * of them broken by a Daze, and the Whiteout as its last phase begins.
 */
public final class WinterWalksIn extends PlayedBoss {

    public WinterWalksIn() {
        super(TickSpeed.NORMAL, 58, "boss yeti", "");
        for (int x = 6; x <= 9; x++) {
            this.build(Type.SNIPER, x, 3);
            this.build(Type.BURST, x, 1);
        }
        this.send(1);
        this.hurt(12, BodyArchetype.LONG_WINTER, 0.74);
        this.afflict(17.5, BodyArchetype.LONG_WINTER, Effect.dazed(ticks(1), DamageSink.none()));
        this.hurt(22, BodyArchetype.LONG_WINTER, 0.49);
        this.hurt(32, BodyArchetype.LONG_WINTER, 0.24);
        this.fell(50, BodyArchetype.LONG_WINTER);
    }
}
