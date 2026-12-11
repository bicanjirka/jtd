package td.enemy;

/**
 * Fires once, as its boss fights its way to {@code phase} of its {@link Phases}, the first being 0, or, if
 * {@code eachAfter}, as each after that begins too: the mark reached counts and not health now, so healing back over it
 * never arms it again.
 */
public record PhaseBeganTrigger(int phase, boolean eachAfter) implements AbilityTrigger, PhaseBound {

    @Override
    public int namedPhase() {
        return this.phase;
    }

    public PhaseBeganTrigger(int phase) {
        this(phase, false);
    }

    /** As each phase of the fight begins, the first too. */
    public static PhaseBeganTrigger each() {
        return new PhaseBeganTrigger(0, true);
    }
}
