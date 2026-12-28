package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.DoubleBinaryOperator;

/**
 * The open land between the forest and the city: grass in low swells, green while people live there and dry once they have
 * fled, the bare stone at the mountains' foot, and the meadow round the hive the village keeps.
 */
final class HiveLand {

    private static final Turf GREEN = new Turf(new Color(0x1C200A), new Color(0x20240C), List.of(new Color(0x24290E), new Color(0x292D10)),
            new Meadow(new Color(0x2A270A), new Color(0x342F0E)));
    private static final Turf DRY = new Turf(new Color(0x1F1C15), new Color(0x231F17), List.of(new Color(0x27231A), new Color(0x2B271D)),
            new Meadow(new Color(0x242013), new Color(0x2C2716)));
    private static final Color STONE_FOOT = new Color(0x1A1918);
    private static final Color STONE = new Color(0x282725);
    private static final List<Color> STONE_LIT = List.of(new Color(0x2C2B29));
    /** Where flowers grow, from the hive's first cell, and how far to their sides, in cells: before it, where no road comes. */
    private static final double[][] BEDS = {{-0.35, 2.55, 0.62, 0.2}, {1.25, 2.6, 0.7, 0.22}};
    /** In cells: how far the meadow runs past the hive's own cells, and how far from a peak its stone gives way to grass. */
    private static final double MEADOW_PAST = 1.3;
    private static final double STONE_PAST = 1.75;
    private static final double STONE_UNEVEN = 1.3;

    private final HiveMap map;
    private final Turf turf;

    /** The tones of grass: in a hollow, on the flat, on a swell from its foot up, and in the meadow. */
    private record Turf(Color hollow, Color flat, List<Color> swells, Meadow meadow) {
    }

    /** The tones of the meadow, without its flowers and under them. */
    private record Meadow(Color grass, Color flowers) {
    }

    HiveLand(HiveMap map, boolean swarms) {
        this.map = map;
        this.turf = swarms ? DRY : GREEN;
    }

    void lay(LaidPieces relief) {
        double west = this.map.woodEast() - 1;
        relief.lay(new Rectangle2D.Double(west, -1, this.map.wide() + 1 - west, this.map.tall() + 2), this.turf.flat());
        Rises swells = new Rises(west, -1, this.map.wide() + 1 - west, this.map.tall() + 2);
        swells.lay(relief, Rises.uneven(2.9, 1.9, 616), (x, y) -> Math.min(this.map.gap(x, y) - 0.35, x - this.map.woodEast() - 0.55), this.turf.hollow(),
                this.turf.swells());
        this.stone(relief);
        this.map.all(LandmarkKind.VILLAGE_HIVE).forEach(hive -> this.meadow(relief, hive));
    }

    /** Bare rock round every peak, that runs out into the grass in tongues; higher where no road crosses it. */
    private void stone(LaidPieces relief) {
        List<Landmark> peaks = this.map.all(LandmarkKind.PEAK);
        if (peaks.isEmpty()) {
            return;
        }
        double west = this.map.woodEast() - 1;
        DoubleBinaryOperator uneven = Rises.uneven(0.9, 0.8, 617);
        DoubleBinaryOperator room = (x, y) -> STONE_PAST + STONE_UNEVEN * (uneven.applyAsDouble(x, y) - 0.5) - HiveMap.toNearest(peaks, x, y);
        Rises rock = new Rises(west, -1, this.map.wide() + 1 - west, 1 + STONE_PAST + 2 * STONE_UNEVEN);
        rock.lay(relief, (_, _) -> 1, room, STONE_FOOT, List.of(STONE));
        rock.lay(relief, Rises.uneven(1.3, 1.1, 619), (x, y) -> Math.min(this.map.gap(x, y) - 0.35, room.applyAsDouble(x, y) - 0.3), STONE_FOOT, STONE_LIT);
    }

    /** Grass round {@code hive} and out to the corner of the board, with flowers before it. */
    private void meadow(LaidPieces relief, Landmark hive) {
        double west = hive.x() - MEADOW_PAST;
        double north = hive.y() - 0.5;
        double east = this.map.wide() + 1;
        double south = this.map.tall() + 1;
        Path2D.Double grass = FlatShapes.smooth(new double[][] {{east, north - 0.1}, {hive.x() + 1.1, north}, {hive.x() + 0.1, north + 0.4},
                {west + 0.8, north + 1.5}, {west + 0.45, north + 2.3}, {west - 0.2, north + 3.1}, {west - 0.4, south}, {east, south}});
        relief.lay(grass, this.turf.meadow().grass());
        for (int i = 0; i < BEDS.length; i++) {
            relief.layWithin(grass, SoftShapes.mass(hive.x() + BEDS[i][0], hive.y() + BEDS[i][1], BEDS[i][2], BEDS[i][3], 0.06, 625 + i), this.turf.meadow().flowers());
        }
    }
}
