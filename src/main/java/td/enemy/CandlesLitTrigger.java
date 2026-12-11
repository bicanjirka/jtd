package td.enemy;

/** Fires each time the last of its {@code candles} lights, from {@code fromPhase} of its fight on, the first being 0. */
public record CandlesLitTrigger(CandleRule candles, int fromPhase) implements AbilityTrigger, PhaseBound {

    @Override
    public int namedPhase() {
        return Math.max(this.fromPhase, this.candles.overInPhase());
    }
}
