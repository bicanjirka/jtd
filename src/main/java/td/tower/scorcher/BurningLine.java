package td.tower.scorcher;

import td.damage.DamageUnits;
import td.term.TermNumbers;
import td.util.TickRate;

/**
 * The ground a breath leaves burning along its line as it ends: patches of {@code radiusCells} laid every
 * {@code stepCells} out to its reach, each burning {@code lifetimeTicks} and feeding {@code pulseUnits} into the burn
 * of whoever stands on it each pulse; or none.
 *
 * @param pulseUnits    what each pulse feeds a burn, in damage units
 * @param lifetimeTicks how long a patch burns
 * @param radiusCells   a patch's radius, in cells
 * @param stepCells     how far apart patches are laid, in cells
 */
public record BurningLine(int pulseUnits, int lifetimeTicks, float radiusCells, float stepCells) {

    private static final float EARTH_POINTS = 10f;
    private static final float EARTH_SECONDS = 3f;
    private static final float EARTH_RADIUS_CELLS = 0.5f;
    private static final float EARTH_STEP_CELLS = 1f;

    private static final BurningLine NONE = new BurningLine(0, 0, 0f, 0f);

    /** No ground: the line goes out with the breath. */
    public static BurningLine none() {
        return NONE;
    }

    /** Scorched Earth's ground. */
    public static BurningLine scorchedEarth() {
        return new BurningLine(DamageUnits.ofPoints(EARTH_POINTS), Math.round(EARTH_SECONDS * TickRate.TICKS_PER_SECOND),
                EARTH_RADIUS_CELLS, EARTH_STEP_CELLS);
    }

    /** Whether a breath leaves any ground. */
    public boolean burns() {
        return this.lifetimeTicks > 0 && this.stepCells > 0f;
    }

    /** What it says of the ground. */
    String describe() {
        return "patches of " + TermNumbers.cells(this.radiusCells) + " radius, one every " + TermNumbers.cells(this.stepCells)
                + " out to its reach, stay alight for " + TermNumbers.seconds(this.lifetimeTicks / TickRate.TICKS_PER_SECOND)
                + ", feeding " + TermNumbers.whole(DamageUnits.inPoints(this.pulseUnits)) + " fuel a pulse into ";
    }
}
