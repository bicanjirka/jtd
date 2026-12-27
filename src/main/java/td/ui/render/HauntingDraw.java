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
        /** The ground torn open across the way it points, where it comes back next, waiting. */
        NEXT,
        /** The same as it opens wide. */
        RETURNS,
        /** The same as it closes behind it, its share how far open it still is. */
        SHUTS,
        /** What goes there ahead of it, from where it left. */
        WISP,
        /** Its lamp, seen all at once. */
        FLASH,
        /** A scrap of cloth, from one that was killed back to the hood that sent it, where it stays. */
        RAG,
        /** A light, from the lane's end where one got through to the hood it feeds. */
        FEEDS,
        /** What trails it, one for each that got through. */
        TRAIL
    }

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            case NEXT, RETURNS, SHUTS, TRAIL, FLASH -> DrawHeight.GROUND;
            case RAG -> DrawHeight.STANDING;
            case WISP, FEEDS -> DrawHeight.HIGH_AIR;
        };
    }
}
