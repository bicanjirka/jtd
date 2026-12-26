package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * The Caldera from its coming to its fall, and its crust: a freeze with quiet after it, one on a chilled crust, two that
 * follow each other too soon for the plates to fall between them, one that it throws off as it erupts, and one after that.
 */
public final class CalderaOpensAndShuts extends PlayedBoss {

    public CalderaOpensAndShuts() {
        super(TickSpeed.NORMAL, 48, "boss magma", "");
        this.send(1);
        this.freeze(5);
        this.afflict(11, BodyArchetype.CALDERA, Effect.chill(0.3f, ticks(5), DamageSink.none()));
        this.freeze(12);
        this.freeze(19);
        this.freeze(20.8);
        this.freeze(27);
        this.hurt(27.5, BodyArchetype.CALDERA, 0.49);
        this.freeze(35);
        this.fell(42, BodyArchetype.CALDERA);
    }

    private void freeze(double at) {
        this.afflict(at, BodyArchetype.CALDERA, Effect.freeze(ticks(1), DamageSink.none()));
    }
}
