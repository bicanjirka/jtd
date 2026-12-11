package td.enemy;

/**
 * Fires once, {@code delayTicks} after spawning, or at a tick each mob draws between {@code delayTicks} and
 * {@code latestTicks} the first time its abilities run, so a column's members don't all fire on one stretch of path.
 * A mob killed first never fires it, since a dead mob no longer ticks.
 */
public record OnceTrigger(int delayTicks, int latestTicks) implements AbilityTrigger {

    public OnceTrigger {
        if (latestTicks < delayTicks) {
            throw new IllegalArgumentException("latestTicks " + latestTicks + " is before delayTicks " + delayTicks);
        }
    }

    /** Fires once, exactly {@code delayTicks} after spawning. */
    public OnceTrigger(int delayTicks) {
        this(delayTicks, delayTicks);
    }

    /** Fires once, at a tick each mob draws between {@code earliestTicks} and {@code latestTicks} after spawning. */
    public static OnceTrigger within(int earliestTicks, int latestTicks) {
        return new OnceTrigger(earliestTicks, latestTicks);
    }

    /** Whether each mob draws its own moment. */
    public boolean hasWindow() {
        return this.latestTicks > this.delayTicks;
    }

    @Override
    public Occasion occasion() {
        return Occasion.ONCE;
    }

    @Override
    public int firstWaitTicks() {
        return this.delayTicks;
    }

    @Override
    public int spreadTicks() {
        return this.latestTicks - this.delayTicks;
    }
}
