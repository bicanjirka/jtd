package td.tower.scorcher;

import td.damage.DamageUnits;
import td.term.TermNumbers;
import td.util.TickRate;

/**
 * The ground a captive's fire leaves burning wherever it is gone from: each pulse feeds {@code pulseUnits} into the burn
 * of whoever stands on it, less and less as it cools over {@code coolsForTicks}; or none.
 *
 * @param pulseUnits    what a pulse feeds a burn while the ground is hottest, in damage units
 * @param coolsForTicks how long a spot burns once the fire has left it
 */
public record ScorchedGround(int pulseUnits, int coolsForTicks) {

    private static final float EARTH_POINTS = 16f;
    private static final float EARTH_SECONDS = 4f;

    private static final ScorchedGround NONE = new ScorchedGround(0, 0);

    /** No ground: it goes out with the fire. */
    public static ScorchedGround none() {
        return NONE;
    }

    /** Scorched Earth's ground. */
    public static ScorchedGround scorchedEarth() {
        return new ScorchedGround(DamageUnits.ofPoints(EARTH_POINTS), Math.round(EARTH_SECONDS * TickRate.TICKS_PER_SECOND));
    }

    /** Whether a fire leaves any ground. */
    public boolean burns() {
        return this.coolsForTicks > 0;
    }

    /** What it says of the ground. */
    String describe() {
        return "it cools over " + TermNumbers.seconds(this.coolsForTicks / TickRate.TICKS_PER_SECOND) + ", at first feeding "
                + TermNumbers.whole(DamageUnits.inPoints(this.pulseUnits)) + " fuel a pulse, in the end a third of that, into ";
    }
}
