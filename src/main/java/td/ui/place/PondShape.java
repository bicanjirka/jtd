package td.ui.place;

import td.ui.paint.FlatShapes;

import java.awt.geom.Path2D;

/** The outline of a pond's water, for the ground it lies in and for whatever moves the water in it. */
public final class PondShape {

    /** As corners round its middle, 1 to the edge of its cells. */
    private static final double[][] WATERLINE = {{-0.89, -0.1}, {-0.77, -0.52}, {-0.43, -0.76}, {0.07, -0.67}, {0.52, -0.85}, {0.8, -0.63},
        {0.88, -0.2}, {0.75, 0.32}, {0.43, 0.67}, {-0.03, 0.77}, {-0.5, 0.75}, {-0.81, 0.47}};

    private PondShape() {
    }

    /** The water of a pond {@code wide} by {@code tall} cells, in cells round their middle. */
    public static Path2D.Double water(int wide, int tall) {
        return line(WATERLINE, wide, tall);
    }

    /** The outline through {@code corners}, each 1 to the edge of {@code wide} by {@code tall} cells, round their middle. */
    static Path2D.Double line(double[][] corners, int wide, int tall) {
        double[][] placed = new double[corners.length][];
        for (int i = 0; i < placed.length; i++) {
            placed[i] = new double[] {corners[i][0] * wide / 2, corners[i][1] * tall / 2};
        }
        return FlatShapes.smooth(placed);
    }
}
