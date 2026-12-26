package td.scripts;

import td.PlayedBoss;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.BodyArchetype;
import td.util.TickSpeed;

/**
 * The Immaculate from its coming to its fall: hurt while clean, it is healed; soiled, it washes itself; soiled too little in
 * its second phase, it does both; and one washing is broken by a freeze.
 */
public final class ImmaculateIsSoiled extends PlayedBoss {

    public ImmaculateIsSoiled() {
        super(TickSpeed.NORMAL, 56, "boss mender", "");
        this.send(1);
        this.hurt(6, BodyArchetype.IMMACULATE, 0.9);
        this.soil(14);
        this.hurt(18.5, BodyArchetype.IMMACULATE, 0.66);
        this.soil(22);
        this.soil(26);
        this.weaken(26.1);
        this.afflict(30.5, BodyArchetype.IMMACULATE, Effect.freeze(ticks(1), DamageSink.none()));
        this.hurt(38, BodyArchetype.IMMACULATE, 0.33);
        this.fell(50, BodyArchetype.IMMACULATE);
    }

    private void soil(double at) {
        this.afflict(at, BodyArchetype.IMMACULATE, Effect.vulnerable(1, ticks(30), DamageSink.none()));
    }

    private void weaken(double at) {
        this.afflict(at, BodyArchetype.IMMACULATE, Effect.withered(ticks(30), DamageSink.none()));
    }
}
