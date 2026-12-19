package td.tower.obelisk;

/**
 * Yesterday: every {@code everyDays}th day the stone's sun runs backward, and each enemy its shadow passes that day is
 * put back where it stood {@code stepTicks} earlier for each stack of Toll it carries, {@code mostTicks} at most. The
 * stone counts the days in notches, one filled at every noon, {@code fullAtStart} of them full before a wave's first;
 * the day the last fills is the backward one. {@link #none()} never turns back.
 */
public record YesterdaySpec(int everyDays, int fullAtStart, int stepTicks, int mostTicks) {

    private static final YesterdaySpec NONE = new YesterdaySpec(0, 0, 0, 0);

    public static YesterdaySpec none() {
        return NONE;
    }

    public static YesterdaySpec every(int everyDays, int fullAtStart, int stepTicks, int mostTicks) {
        return new YesterdaySpec(everyDays, fullAtStart, stepTicks, mostTicks);
    }

    public boolean turnsBack() {
        return this.everyDays > 0;
    }

    /** Whether day {@code day} of the wave, the first being 0, runs backward. */
    public boolean runsBackward(int day) {
        return this.turnsBack() && this.notchesFullOn(day) == this.everyDays;
    }

    /** How many notches are full on day {@code day} of the wave: the one its noon filled among them. */
    public int notchesFullOn(int day) {
        return this.turnsBack() ? Math.floorMod(this.fullAtStart + day, this.everyDays) + 1 : 0;
    }

    /** How far back an enemy carrying {@code toll} stacks of Toll is put, in live ticks. */
    public int ticksBackFor(int toll) {
        return Math.min(this.mostTicks, toll * this.stepTicks);
    }
}
