package td.ui.render;

import td.board.Landmark;

import java.util.Optional;

/**
 * One thing that stands on a level's place, as the scene holds it: a landmark, the row it sorts at among towers and
 * enemies, and the ground of a road it covers, if it covers any. How it looks is its place's, by the stage it stands in.
 *
 * @param row   in cells down from the board's top edge: what stands at a lesser row is behind it, at a greater one before it
 * @param cover the ground it stands over, where whoever walks the road is under it or inside it
 */
public record SceneryPiece(Landmark landmark, double row, Optional<Cover> cover) {

    /** The row of what stands beyond the board's top edge: behind everything on the board and all that comes over the edge. */
    public static final double SKYLINE = Double.NEGATIVE_INFINITY;
    /**
     * How far behind its front a piece's back sorts, in board pixels: room for whoever is inside, and too little for
     * anything else to stand in.
     */
    static final float BACK = 0.5f;

    /**
     * {@code landmark} standing on its cells and covering no road, sorted at its foot: where a tower on its nearest row of
     * cells would be. One with no cell on the board is skyline.
     */
    public static SceneryPiece of(Landmark landmark) {
        int below = landmark.y() + landmark.tall();
        return new SceneryPiece(landmark, below <= 0 ? SKYLINE : below - 0.5, Optional.empty());
    }

    /** This sorted at {@code row}: a piece others walk on sorts at its far edge, so they are painted on it. */
    public SceneryPiece sortedAt(double row) {
        return new SceneryPiece(this.landmark, row, this.cover);
    }

    /** This standing over {@code ground}: it is painted as a back and a front, and whoever is under it between the two. */
    public SceneryPiece over(Cover ground) {
        return new SceneryPiece(this.landmark, this.row, Optional.of(ground));
    }

    /** The row its front is painted at, on a board of {@code scale} pixels a cell. */
    float frontRow(int scale) {
        return (float) (this.row * scale);
    }

    /**
     * Ground a piece stands over, in cells: a block of it from {@code x, y} on. A lane that runs over it the cover's
     * {@link Way} passes under the piece there, or into it.
     */
    public record Cover(double x, double y, double wide, double tall, Way way) {

        /** Which roads over a covered ground are under the piece. */
        public enum Way {
            /** Every road: a mouth, a gate. */
            ANY,
            /** Only one that runs up or down the screen there: one that runs across is on the piece, as on a bridge. */
            DOWN,
            /** Only one that runs across the screen there. */
            ACROSS
        }

        /** The ground {@code wide} by {@code tall} cells from {@code x, y} on, of every road that runs over it. */
        public static Cover of(double x, double y, double wide, double tall) {
            return new Cover(x, y, wide, tall, Way.ANY);
        }

        /** This of the roads that run {@code way} alone. */
        public Cover of(Way way) {
            return new Cover(this.x, this.y, this.wide, this.tall, way);
        }

        /**
         * How far along the step {@code dx, dy} from {@code fromX, fromY} a road comes onto this ground, or with
         * {@code leaving} how far along it it goes off it or the step ends on it: 0 to 1, and not a number where the
         * step misses the ground.
         */
        double crossedFrom(double fromX, double fromY, double dx, double dy, boolean leaving) {
            double first = 0;
            double last = 1;
            double[] lows = {this.x - fromX, this.y - fromY};
            double[] highs = {this.x + this.wide - fromX, this.y + this.tall - fromY};
            double[] steps = {dx, dy};
            for (int axis = 0; axis < steps.length; axis++) {
                if (steps[axis] == 0) {
                    if (lows[axis] > 0 || highs[axis] < 0) {
                        return Double.NaN;
                    }
                    continue;
                }
                double one = lows[axis] / steps[axis];
                double other = highs[axis] / steps[axis];
                first = Math.max(first, Math.min(one, other));
                last = Math.min(last, Math.max(one, other));
            }
            if (first > last) {
                return Double.NaN;
            }
            return leaving ? last : first;
        }

        /** Whether a road that runs from {@code fromX, fromY} to {@code toX, toY} over it runs its way. */
        boolean takes(double fromX, double fromY, double toX, double toY) {
            double down = Math.abs(toY - fromY);
            double across = Math.abs(toX - fromX);
            return switch (this.way) {
                case ANY -> true;
                case DOWN -> down > across;
                case ACROSS -> across > down;
            };
        }
    }
}
