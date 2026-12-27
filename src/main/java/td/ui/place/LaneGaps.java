package td.ui.place;

import td.path.ArcLengthPath;

import java.util.List;

/** Tells how far a spot lies from the lanes, so that a relief can die out toward them. */
final class LaneGaps {

    /** Farther than any relief asks about. */
    private static final double FAR = 99;

    private final List<ArcLengthPath> lanes;
    private final double cell;

    LaneGaps(Place.Site site) {
        this.lanes = site.lanes();
        this.cell = site.board().scale();
    }

    /** In cells, how far {@code x, y} is from the nearest lane. */
    double at(double x, double y) {
        double least = FAR;
        for (ArcLengthPath lane : this.lanes) {
            least = Math.min(least, lane.nearest(x * this.cell, y * this.cell).distance() / this.cell);
        }
        return least;
    }
}
