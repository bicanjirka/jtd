package td.ui.place;

import td.board.Landmark;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/** The forest between the hive and the open land: a dark floor, moss in broad masses that keep off the roads, and the track it has taken back. */
final class HiveWood {

    private static final Color FLOOR = new Color(0x16190D);
    private static final Color SUNK = new Color(0x101309);
    private static final List<Color> MOSS = List.of(new Color(0x1B1F10), new Color(0x212614));
    private static final Color LEAF_DARK = new Color(0x1A2612);
    private static final Color LEAF = new Color(0x2A381B);
    /** In cells: how far apart the turns of its edge are, and how far under the comb it runs. */
    private static final double TURN = 1.5;
    private static final double UNDER = 1.5;

    private final HiveMap map;

    HiveWood(HiveMap map) {
        this.map = map;
    }

    void lay(LaidPieces relief) {
        Shape floor = this.floor();
        relief.lay(floor, FLOOR);
        this.moss(relief, floor);
    }

    private Shape floor() {
        List<double[]> edge = new ArrayList<>();
        double west = this.map.woodWest() - UNDER;
        edge.add(new double[] {west, -1});
        for (int i = 0; -1 + i * TURN < this.map.tall() + 2; i++) {
            edge.add(new double[] {this.map.woodEast() + 0.15 + 0.8 * (Noise.of(i, 631) - 0.5), -1 + i * TURN});
        }
        edge.add(new double[] {west, this.map.tall() + 2});
        return FlatShapes.smooth(edge.toArray(double[][]::new));
    }

    private void moss(LaidPieces relief, Shape floor) {
        double west = this.map.woodWest() - UNDER;
        Rises rises = new Rises(west, -1, this.map.woodEast() + 1 - west, this.map.tall() + 2);
        LaidPieces moss = new LaidPieces();
        rises.lay(moss, Rises.uneven(1.7, 2.3, 641), (x, y) -> this.map.gap(x, y) - 0.3, SUNK, MOSS);
        relief.layWithin(floor, moss);
    }

    /** Undergrowth over the cells of {@code track}: bushes of all sizes on moss, for nobody has come by for long. */
    static void overgrow(LaidPieces relief, Landmark track) {
        double x = track.x() + track.wide() / 2.0;
        relief.lay(SoftShapes.mass(x, track.y() + track.tall() / 2.0, 0.52, track.tall() / 2.0 + 0.1, 0.1, 650), MOSS.getLast());
        for (int i = 0; i < track.tall() * 2; i++) {
            boolean isLarge = i % 2 == 0;
            double at = x + (i / 2 % 2 == 0 == isLarge ? -0.17 : 0.2) + 0.1 * (Noise.of(i, 651) - 0.5);
            double foot = track.y() + 0.3 + i / 2.0 + 0.16 * (Noise.of(i, 653) - 0.5);
            double reach = (isLarge ? 0.36 : 0.23) + 0.05 * Noise.of(i, 652);
            relief.lay(SoftShapes.mass(at + 0.06, foot + 0.12, reach, reach * 0.8, 0.16, 660 + i), SUNK);
            relief.lay(SoftShapes.mass(at, foot, reach, reach * 0.8, 0.16, 660 + i), LEAF_DARK);
            relief.lay(SoftShapes.mass(at - 0.06, foot - 0.08, reach * 0.68, reach * 0.48, 0.16, 680 + i), LEAF);
        }
    }
}
