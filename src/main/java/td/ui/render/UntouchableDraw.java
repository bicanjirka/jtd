package td.ui.render;

/**
 * What the Untouchable's blades do round ({@code x, y}), as far out as {@code reach}.
 *
 * @param heading which way it goes
 * @param share   how far the piece has run, 0 to 1; of a guard, how much of it holds
 * @param seed    the piece's own number, which turns it
 * @param last    whether its last phase runs
 */
public record UntouchableDraw(Piece piece, float x, float y, float reach, double heading, float share, int seed, boolean last,
                              float alpha) implements UntouchableBossDraw {

    /** Which piece. */
    public enum Piece {
        /** One stroke of its blade round it. */
        STROKE,
        /** Its crossed blades, held before it. */
        GUARD,
        /** Those blades, flying off it. */
        GUARD_BROKEN,
        /** Where its blade points, over the board. */
        LINE,
        /** A cut across the board. */
        CLEAVE
    }

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            case LINE -> DrawHeight.GROUND;
            case STROKE, GUARD -> DrawHeight.LOW_AIR;
            case GUARD_BROKEN, CLEAVE -> DrawHeight.HIGH_AIR;
        };
    }
}
