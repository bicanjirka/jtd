package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * The Keeper of Hours from its coming to its fall: two regular turns of time and one that a freeze breaks, its stand with
 * two hordes, the glass with the last of them, a turn after it, and the end.
 */
public final class KeeperTurnsTheHour extends PlayedBoss {

    public KeeperTurnsTheHour() {
        super(TickSpeed.NORMAL, 112, level("The Last Hour", "keeperOfHours", "", ""));
        this.send(1);
        this.afflict(33.2, BodyArchetype.KEEPER, Effect.freeze(ticks(1), DamageSink.none()));
        this.hurt(56, BodyArchetype.KEEPER, 0.49);
        this.hurt(74, BodyArchetype.KEEPER, 0.32);
        this.fell(104, BodyArchetype.KEEPER);
    }
}
