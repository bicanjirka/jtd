package td.enemy;

/**
 * Fires each time its caster crosses from one piece of its course to the next, at one {@code side} of the crossing, from
 * {@code firstPhase} of its fight on, the first being 0.
 */
public record CrossingTrigger(Side side, int firstPhase) implements AbilityTrigger, PhaseBound {

    @Override
    public int namedPhase() {
        return this.firstPhase;
    }

    /** Where of a crossing it fires. */
    public enum Side {
        /** Not at one but half way to it, or as it is back on the board past that. */
        HALF_WAY,
        /** As it steps off the board, at the end of a piece. */
        LEAVES,
        /** As it is back on it, from a crossing or from wherever else it was away. */
        COMES_BACK
    }

    public static CrossingTrigger leaves() {
        return new CrossingTrigger(Side.LEAVES, 0);
    }

    public static CrossingTrigger halfWay() {
        return new CrossingTrigger(Side.HALF_WAY, 0);
    }

    public static CrossingTrigger comesBack() {
        return new CrossingTrigger(Side.COMES_BACK, 0);
    }

    public CrossingTrigger fromPhase(int first) {
        return new CrossingTrigger(this.side, first);
    }
}
