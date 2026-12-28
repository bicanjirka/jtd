package td.ui.place;

import td.board.Landmark;
import td.ui.paint.FlatShapes;

import java.awt.Color;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/** The forest between the hive and the open land: a dark floor, moss in broad masses that keep off the roads, and the track it has taken back. */
final class HiveWood {

    private static final Color FLOOR = new Color(0x12170E);
    private static final Color SUNK = new Color(0x0C100A);
    private static final List<Color> MOSS = List.of(new Color(0x161D11), new Color(0x1A2415));
    private static final Color BRUSH = new Color(0x182010);
    private static final Color BRUSH_LIT = new Color(0x202A15);
    /** Where the light catches the undergrowth, from its middle, and how far to the sides; down the track in shares of its length. */
    private static final double[][] SPRAYS = {{-0.24, -0.74, 0.2, 0.13}, {0.16, -0.52, 0.3, 0.11}, {-0.2, -0.14, 0.2, 0.19}, {0.2, 0.14, 0.24, 0.1},
        {-0.05, 0.44, 0.34, 0.12}, {0.26, 0.78, 0.17, 0.12}};
    /** Its edge toward the open land, from the north: how far down the board, and how far past its last trees; grass runs into it in one bay. */
    private static final double[][] EDGE = {{-1, 0.1}, {0.3, 0.12}, {1.3, 0.2}, {2.1, 0.42}, {2.65, 0.05}, {3.05, -0.55}, {3.55, -0.62}, {4, -0.1}, {4.6, 0.38},
        {5.3, 0.12}, {5.9, -0.3}, {6.6, -0.16}, {8, 0.39}, {9.5, 0.28}, {11, 0.19}, {12.5, -0.16}, {14, 0.05}};
    /** In cells: how far under the comb it runs. */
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
        for (double[] at : EDGE) {
            edge.add(new double[] {this.map.woodEast() + at[1], at[0]});
        }
        edge.add(new double[] {west, this.map.tall() + 2});
        return FlatShapes.smooth(edge.toArray(double[][]::new));
    }

    private void moss(LaidPieces relief, Shape floor) {
        double west = this.map.woodWest() - UNDER;
        Rises rises = new Rises(west, -1, this.map.woodEast() + 1 - west, this.map.tall() + 2);
        LaidPieces moss = new LaidPieces();
        rises.lay(moss, Rises.uneven(2.2, 2.9, 643), (x, y) -> Math.min(this.map.gap(x, y) - 0.3, this.map.woodEast() - 0.3 - x), SUNK, MOSS);
        relief.layWithin(floor, moss);
    }

    /** Undergrowth over the cells of {@code track}, one low tangle as wide as the track was: nobody has come by for long. */
    static void overgrow(LaidPieces relief, Landmark track) {
        double x = track.x() + track.wide() / 2.0;
        double y = track.y() + track.tall() / 2.0;
        double tall = track.tall() / 2.0;
        relief.lay(SoftShapes.mass(x, y, 0.58, tall + 0.12, 0.08, 650), MOSS.getFirst());
        relief.lay(SoftShapes.thicket(x + 0.05, y + 0.07, 0.42, tall - 0.04, 651), SUNK);
        Shape tangle = SoftShapes.thicket(x, y, 0.42, tall - 0.04, 651);
        relief.lay(tangle, BRUSH);
        for (int i = 0; i < SPRAYS.length; i++) {
            double[] at = SPRAYS[i];
            relief.layWithin(tangle, SoftShapes.thicket(x + at[0], y + at[1] * tall, at[2], at[3] * tall, 660 + i), BRUSH_LIT);
        }
    }
}
