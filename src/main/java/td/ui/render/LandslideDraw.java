package td.ui.render;

/**
 * One thing the Landslide's stone does round ({@code x, y}).
 *
 * @param headingRadians the way the body it comes of was walking, or the way it runs
 * @param share          how far on it is, 0 to 1
 * @param seed           its own number: what makes it unlike another
 */
public record LandslideDraw(Piece piece, float x, float y, float reach, double headingRadians, float share, int seed)
        implements LandslideBossDraw {

    /** What of it. */
    public enum Piece {
        /** Light running into the cracks a body will part along, its stone shaking loose. */
        CRACKS,
        /** Stones shaken out of the ground all round a whole one, hanging over it. */
        LIFTED,
        /** The ground torn open right across the board, along {@code headingRadians}, and closing. */
        CHASM,
        /** Boulders thrown out as it bursts, lying till they sink. */
        BURST,
        /** Dust rolled out along the ground as it bursts. */
        DUST,
        /** The rubble left where it burst. */
        RUBBLE,
        /** The stones of a small one that died, set on one another. */
        CAIRN
    }

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            case DUST, RUBBLE, CHASM -> DrawHeight.GROUND;
            case CRACKS, LIFTED, BURST, CAIRN -> DrawHeight.STANDING;
        };
    }
}
