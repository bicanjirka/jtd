package td.enemy;

/**
 * Fires when a hit breaks the last shield on it, or a Backlash the only one as it goes up, if phase {@code phase} of its fight, the first being 0, raised the
 * first of the shields that stood there together; but once for a phase, whoever shields it again.
 */
public record ShieldBrokenTrigger(int phase) implements AbilityTrigger, PhaseBound {

    @Override
    public int namedPhase() {
        return this.phase;
    }
}
