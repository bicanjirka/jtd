package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

/**
 * The Untouchable from its coming to its fall, past towers that hurt it: it takes its stance, once is stopped in it, crosses
 * its blades, and cuts the towers off as its last phase begins.
 */
public final class UntouchableIsTouched extends PlayedBoss {

    public UntouchableIsTouched() {
        super(TickSpeed.NORMAL, 48, "boss skirmisher", "");
        for (int x = 6; x <= 9; x++) {
            this.build(Type.SNIPER, x, 3);
            this.build(Type.BURST, x, 1);
        }
        this.send(1);
        this.afflict(17.5, BodyArchetype.UNTOUCHABLE, Effect.freeze(ticks(1), DamageSink.none()));
        this.hurt(22, BodyArchetype.UNTOUCHABLE, 0.66);
        this.hurt(32, BodyArchetype.UNTOUCHABLE, 0.33);
        this.fell(42, BodyArchetype.UNTOUCHABLE);
    }
}
