package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.geom.Path2D;
import java.util.List;

/** The open land between the forest and the city: low swells of earth, and the meadow round the hive the village keeps. */
final class HiveLand {

    private static final Color HOLLOW = new Color(0x23170C);
    private static final List<Color> LIT = List.of(new Color(0x2E2011), new Color(0x362614));
    private static final List<Color> DARK = List.of(new Color(0x2A1C10), new Color(0x2D1F13));
    private static final Color MEADOW = new Color(0x1F1D0B);
    private static final Color FLOWERS = new Color(0x2B270C);
    /** Where flowers grow, from the hive's first cell, and how far to their sides, in cells: before it, where no road comes. */
    private static final double[][] BEDS = {{-0.35, 2.55, 0.62, 0.2}, {1.25, 2.6, 0.7, 0.22}};
    /** In cells: how far the meadow runs past the hive's own cells. */
    private static final double MEADOW_PAST = 1.3;

    private final HiveMap map;
    private final boolean swarms;

    HiveLand(HiveMap map, boolean swarms) {
        this.map = map;
        this.swarms = swarms;
    }

    void lay(LaidPieces relief) {
        this.swells(relief);
        this.map.all(LandmarkKind.VILLAGE_HIVE).forEach(hive -> this.meadow(relief, hive));
    }

    /** Low rises wherever the roads leave room. */
    private void swells(LaidPieces relief) {
        double west = this.map.woodEast() - 1;
        Rises rises = new Rises(west, -1, this.map.wide() + 1 - west, this.map.tall() + 2);
        rises.lay(relief, Rises.uneven(2.9, 1.9, 611), this::roomForSwells, HOLLOW, this.swarms ? DARK : LIT);
    }

    /** Off the roads, the forest's edge and the ground people tread. */
    private double roomForSwells(double x, double y) {
        double open = Math.min(this.map.gap(x, y) - 0.35, x - this.map.woodEast() - 0.55);
        return Math.min(open, this.map.fromDwellings(x, y) - 0.9);
    }

    /** Grass round {@code hive} and out to the corner of the board, with flowers before it. */
    private void meadow(LaidPieces relief, Landmark hive) {
        double west = hive.x() - MEADOW_PAST;
        double north = hive.y() - 0.5;
        double east = this.map.wide() + 1;
        double south = this.map.tall() + 1;
        Path2D.Double grass = FlatShapes.smooth(new double[][] {{east, north - 0.1}, {hive.x() + 1.1, north}, {hive.x() + 0.1, north + 0.4},
                {west + 0.8, north + 1.5}, {west + 0.45, north + 2.3}, {west - 0.2, north + 3.1}, {west - 0.4, south}, {east, south}});
        relief.lay(grass, MEADOW);
        for (int i = 0; i < BEDS.length; i++) {
            relief.layWithin(grass, SoftShapes.mass(hive.x() + BEDS[i][0], hive.y() + BEDS[i][1], BEDS[i][2], BEDS[i][3], 0.06, 625 + i), FLOWERS);
        }
    }
}
