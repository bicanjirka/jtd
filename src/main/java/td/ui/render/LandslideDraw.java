package td.ui.render;

/**
 * One thing the Landslide's stone does round ({@code x, y}).
 *
 * @param headingRadians the way the body it comes of was walking
 * @param share          how far on it is, 0 to 1
 * @param seed           its own number: what makes it unlike another
 */
public record LandslideDraw(Piece piece, float x, float y, float reach, double headingRadians, float share, int seed)
        implements LandslideBossDraw {

    /** What of it. */
    public enum Piece {
        /** Light running into the cracks a body will part along, its stone shaking loose. */
        CRACKS,
        /** Boulders thrown out as it bursts, lying till they sink. */
        BURST,
        /** Dust rolled out along the ground as it bursts. */
        DUST,
        /** The rubble left where it burst. */
        RUBBLE,
        /** The stones of a small one that died, set on one another. */
        CAIRN
    }
}
