package td.ui.render;

/**
 * A moment of the Last Lap's fight, at ({@code body}'s place).
 *
 * @param share how far it has run, 0 to 1
 */
public record LastLapBurstDraw(Piece piece, EnemyBodyDraw body, float reach, float share, boolean last) implements LastLapBossDraw {

    @Override
    public boolean floatsBefore() {
        return this.piece == Piece.CAUGHT;
    }

    /** Which moment. */
    public enum Piece {
        /** It runs into its shadow and takes its life. */
        CAUGHT,
        /** The shadow comes to the end of the lap uncaught. */
        LOST,
        /** It is hurt enough to lose a strip of its scarf. */
        HURT
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.HIGH_AIR;
    }
}
