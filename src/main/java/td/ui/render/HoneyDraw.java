package td.ui.render;

/**
 * A wall of honey coming down the board over all that lies west of {@code edge}, in board pixels.
 *
 * @param lies    whether this is the sheet it leaves on the ground, with its light and shade there, rather than its lip
 * @param foot    where the board ends
 * @param front   how far down its front has run, past the foot too
 * @param drained how much of the sheet has run off since the front was at the foot, 0 to 1
 */
public record HoneyDraw(boolean lies, float edge, float foot, float front, float drained, int seed, float cell) implements LevelSpellDraw {

    /** How tall the lip is over its foot, in cells. */
    public static final float LIP_CELLS = 1.35f;
    /** How far nearer than its middle, in cells, the foot of a tower lies. */
    private static final float FOOTING_CELLS = 0.6f;

    /** The lip that leaves this sheet. */
    public HoneyDraw lip() {
        return new HoneyDraw(false, this.edge, this.foot, this.front, this.drained, this.seed, this.cell);
    }

    /** The row of its lip, as far over its upper edge as a footing reaches down: whatever stands nearer stands out of the honey whole. */
    public float row() {
        return Math.max(0, this.front - (LIP_CELLS + FOOTING_CELLS) * this.cell);
    }
}
