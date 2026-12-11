package td.enemy;

/**
 * Fires once, as its boss fights its way to {@code phase} of its {@link Phases}, the first being 0: the mark reached
 * counts and not health now, so healing back over it never arms it again.
 */
public record PhaseBeganTrigger(int phase) implements AbilityTrigger {

    @Override
    public int namedPhase() {
        return this.phase;
    }

    @Override
    public Occasion occasion() {
        return Occasion.ONE_EVENT;
    }

    @Override
    public boolean evenWhileHeld() {
        return true;
    }
}
