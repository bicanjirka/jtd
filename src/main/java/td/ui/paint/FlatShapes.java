package td.ui.paint;

import java.awt.geom.Path2D;

/** The flat shapes art is cut from. */
public final class FlatShapes {

    private FlatShapes() {
    }

    public static Path2D.Double polygon(double[]... corners) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(corners[0][0], corners[0][1]);
        for (int i = 1; i < corners.length; i++) {
            path.lineTo(corners[i][0], corners[i][1]);
        }
        path.closePath();
        return path;
    }

    /** The polygon through {@code corners} laid out round {@code x, y}, {@code r} to a unit, what is above it {@code tall} times as high. */
    public static Path2D.Double polygonAt(double[][] corners, double x, double y, double r, double tall) {
        double[][] placed = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            placed[i] = new double[] {x + corners[i][0] * r, y + (corners[i][1] < 0 ? corners[i][1] * tall : corners[i][1]) * r};
        }
        return polygon(placed);
    }

    /** A sliver from {@code (x0, y0)} to {@code (x1, y1)}, {@code wide} in its middle and sharp at both ends. */
    public static Path2D.Double sliver(double x0, double y0, double x1, double y1, double wide) {
        double length = Math.max(1e-6, Math.hypot(x1 - x0, y1 - y0));
        double nx = -(y1 - y0) / length * wide / 2;
        double ny = (x1 - x0) / length * wide / 2;
        double mx = (x0 + x1) / 2;
        double my = (y0 + y1) / 2;
        return polygon(new double[] {x0, y0}, new double[] {mx + nx, my + ny}, new double[] {x1, y1},
                new double[] {mx - nx, my - ny});
    }
}
