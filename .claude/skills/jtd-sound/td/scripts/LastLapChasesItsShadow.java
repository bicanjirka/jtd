package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * The Last Lap from its coming to its fall on the short lane: slowed all along its first lap, so that its shadow gets away on
 * the second, and left to run on that, so that it catches the shadow on the last.
 */
public final class LastLapChasesItsShadow extends PlayedBoss {

    public LastLapChasesItsShadow() {
        super(TickSpeed.NORMAL, 90, "", "boss runner");
        this.send(1);
        this.afflict(2, BodyArchetype.LAST_LAP, Effect.chill(0.1f, ticks(38), DamageSink.none()));
        this.hurt(75, BodyArchetype.LAST_LAP, 0.5);
        this.fell(81, BodyArchetype.LAST_LAP);
    }
}
