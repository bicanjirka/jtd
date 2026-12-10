package td.enemy;

/**
 * The candles an enemy keeps, which what weakens it lights.
 *
 * @param count       how many there are
 * @param restTicks   how long after one lights before the next can
 * @param outTicks    how long they all stay out once every one was lit
 * @param overInPhase the phase of its fight in which its candles are over, the first being 0
 */
public record CandleRule(int count, int restTicks, int outTicks, int overInPhase) {

    public CandleRule {
        if (count < 1 || restTicks < 0 || outTicks < 0) {
            throw new IllegalArgumentException("Candles must be there to light, was " + count + ", " + restTicks + ", " + outTicks);
        }
    }
}
