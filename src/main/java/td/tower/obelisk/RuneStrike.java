package td.tower.obelisk;

/**
 * What a stone's rune does to an enemy it strikes. {@link #none()} does nothing.
 *
 * @param dazeTicks    how long the strike Dazes it; 0 for no Daze
 * @param agesTicks    how long the strike puts Ages on it; 0 for none
 * @param shadowPoints the Shadow damage the strike deals, in points; 0 for none
 * @param crackStacks  the Crack the strike puts on it, and as many Singe; 0 for none
 * @param crackTicks   how long that Crack and Singe last
 */
public record RuneStrike(int dazeTicks, int agesTicks, float shadowPoints, int crackStacks, int crackTicks) {

    private static final RuneStrike NONE = new RuneStrike(0, 0, 0f, 0, 0);

    public static RuneStrike none() {
        return NONE;
    }

    /** A strike that Dazes for {@code ticks}. */
    public static RuneStrike dazing(int ticks) {
        return new RuneStrike(ticks, 0, 0f, 0, 0);
    }

    /** A strike that puts Ages on for {@code ticks}. */
    public static RuneStrike aging(int ticks) {
        return new RuneStrike(0, ticks, 0f, 0, 0);
    }

    /** A strike of {@code points} Shadow damage that puts {@code stacks} Crack and as many Singe on for {@code ticks}. */
    public static RuneStrike shadowed(float points, int stacks, int ticks) {
        return new RuneStrike(0, 0, points, stacks, ticks);
    }
}
