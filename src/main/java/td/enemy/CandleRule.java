package td.enemy;

import td.enemy.MobMoments.Moment;
import td.world.LoadedLevel;

/**
 * The candles an enemy keeps, which what weakens it lights.
 *
 * @param count       how many there are
 * @param restTicks   how long after one lights before the next can
 * @param outTicks    how long they all stay out once every one was lit
 * @param overInPhase the phase of its fight in which its candles are over, the first being 0
 */
public record CandleRule(int count, int restTicks, int outTicks, int overInPhase) implements EnemyMechanic {

    public CandleRule {
        if (count < 1 || restTicks < 0 || outTicks < 0) {
            throw new IllegalArgumentException("Candles must be there to light, was " + count + ", " + restTicks + ", " + outTicks);
        }
    }

    /** Each time the last of them lights. */
    public MomentTrigger lit() {
        return new MomentTrigger(Moment.CANDLES_LIT, "each time the last of its " + this.count + " candles lights", true);
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobCandles(this);
    }

    /** Its fight comes to the phase they are over in. */
    @Override
    public boolean fits(EnemyDefinition definition) {
        return this.overInPhase <= definition.fight().phases().later().size();
    }
}
