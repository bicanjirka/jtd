package td.enemy;

/**
 * Turns time back {@code windowTicks} for every enemy on the board, its caster too: each goes back to the health it
 * had then and, but for the caster, to where it stood, and what was killed since stands again, unpaid. No other Boss is turned back. Health
 * comes back as a rewind's does, a heal; steps come back whatever holds the enemy. In a Beacon's daylight it turns only
 * its caster.
 */
public record TurnBackTimeAction(int windowTicks) implements RestoringAction {

    public TurnBackTimeAction {
        if (windowTicks < 1 || windowTicks > RewindAction.LONGEST_TICKS) {
            throw new IllegalArgumentException("Time goes back between 1 and " + RewindAction.LONGEST_TICKS
                    + " ticks, was " + windowTicks);
        }
    }

    @Override
    public EffectTarget target() {
        return new BoardTarget();
    }

    /** It restores, so a hex that turns restoring against its target picks it. */
    @Override
    public boolean appliesEffects() {
        return true;
    }
}
