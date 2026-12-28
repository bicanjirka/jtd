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
    private static final Color MEADOW = new Color(0x1D1D08);
    private static final Color MEADOW_FOOT = new Color(0x181807);
    private static final List<Color> MEADOW_LIT = List.of(new Color(0x202109), new Color(0x25260C));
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
        rises.lay(relief, Rises.uneven(2.9, 1.9, 611), (x, y) -> Math.min(this.map.gap(x, y) - 0.35, this.map.fromDwellings(x, y) - 0.9), HOLLOW, this.swarms ? DARK : LIT);
    }

    /** Grass round {@code hive} and out to the corner of the board, lighter where it lies in the open. */
    private void meadow(LaidPieces relief, Landmark hive) {
        double west = hive.x() - MEADOW_PAST;
        double north = hive.y() - 0.5;
        double east = this.map.wide() + 1;
        double south = this.map.tall() + 1;
        Path2D.Double grass = FlatShapes.smooth(new double[][] {{east, north - 0.1}, {hive.x() + 1.1, north}, {hive.x() + 0.1, north + 0.4},
                {west + 0.8, north + 1.5}, {west + 0.45, north + 2.3}, {west - 0.2, north + 3.1}, {west - 0.4, south}, {east, south}});
        relief.lay(grass, MEADOW);
        LaidPieces rise = new LaidPieces();
        new Rises(west - 1, north - 1, east - west + 1, south - north + 1)
                .lay(rise, Rises.uneven(1.5, 1.1, 621), (x, y) -> this.map.gap(x, y) - 0.3, MEADOW_FOOT, MEADOW_LIT);
        relief.layWithin(grass, rise);
    }
}
