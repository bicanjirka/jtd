package td.ui.render;

/**
 * One piece of the Haunting's fight.
 *
 * @param reach how big it is, in board pixels
 * @param toX   where it goes or points
 * @param share how far along it is, 0 to 1
 * @param count how many it stands for
 */
public record HauntingDraw(Piece piece, float x, float y, float reach, float toX, float toY, float share, int count, float seconds)
        implements HauntingBossDraw {

    /** What it is. */
    public enum Piece {
        /** The ring where it comes back next, waiting. */
        NEXT,
        /** The ring as it closes on it. */
        RETURNS,
        /** What goes there ahead of it, from where it left. */
        WISP,
        /** Its lamp, seen all at once. */
        FLASH,
        /** The hood it left standing. */
        HOOD,
        /** What trails it, one for each that got through. */
        TRAIL,
        /** Where it fell. */
        SHROUD
    }

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            case NEXT, RETURNS, TRAIL, SHROUD -> DrawHeight.GROUND;
            case HOOD -> DrawHeight.STANDING;
            case WISP -> DrawHeight.HIGH_AIR;
            case FLASH -> DrawHeight.LOW_AIR;
        };
    }
}
