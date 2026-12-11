package td.ui.render;

/**
 * One piece of the storm's bond: the arc a survivor sends to where its kin will rise, the star there with the seconds
 * left round it, the strike its kin rises in, or the arc fallen with the survivor.
 *
 * @param x     where it starts, a survivor's foot or a risen body's, with {@code y}
 * @param toX   where the kin rises, with {@code toY}
 * @param share how far it has come: the arc grown, the count run, the strike or the fall gone by, 0 to 1
 * @param alpha how strongly it shows
 * @param cell  a cell, in board pixels
 * @param seed  what its joints are bent by, so one arc keeps its shape from frame to frame
 */
public record StormTwinsDraw(Piece piece, float x, float y, float toX, float toY, float share, float alpha, float cell, int seed)
        implements StormTwinsBossDraw {

    /** What it is. */
    public enum Piece {
        /** The stepped white line from the survivor toward the star, grown as the count runs. */
        ARC,
        /** The star at the crossing where the kin rises, with a notch for each second of the count, the spent ones dark. */
        STAR,
        /** The bolt the kin rises in, and the one pulse it sends over the board. */
        STRIKE,
        /** The arc broken off as its survivor fell in time, its pieces lying where they dropped. */
        BROKEN
    }

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            case ARC, STAR -> DrawHeight.SIGNAL;
            case STRIKE -> DrawHeight.HIGH_AIR;
            case BROKEN -> DrawHeight.GROUND;
        };
    }
}
