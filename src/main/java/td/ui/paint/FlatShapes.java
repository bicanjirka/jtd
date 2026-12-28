package td.ui.paint;

import java.awt.geom.Path2D;

/** The flat shapes art is cut from. */
public final class FlatShapes {

    private FlatShapes() {
    }

    public static Path2D.Double polygon(double[]... corners) {
        Path2D.Double path = new Path2D.Double();
        for (double[] corner : corners) {
            to(path, corner[0], corner[1]);
        }
        path.closePath();
        return path;
    }

    /** A smooth closed outline through {@code points}. */
    public static Path2D.Double smooth(double[][] points) {
        int n = points.length;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(points[0][0], points[0][1]);
        for (int i = 0; i < n; i++) {
            double[] before = points[(i + n - 1) % n];
            double[] a = points[i];
            double[] b = points[(i + 1) % n];
            double[] after = points[(i + 2) % n];
            p.curveTo(a[0] + (b[0] - before[0]) / 6, a[1] + (b[1] - before[1]) / 6, b[0] - (after[0] - a[0]) / 6,
                    b[1] - (after[1] - a[1]) / 6, b[0], b[1]);
        }
        p.closePath();
        return p;
    }

    /** Goes on to {@code (x, y)} in a straight line, or begins {@code path} there if it has not begun. */
    public static void to(Path2D path, double x, double y) {
        if (path.getCurrentPoint() == null) {
            path.moveTo(x, y);
        } else {
            path.lineTo(x, y);
        }
    }

    /** A diamond round {@code (x, y)}, {@code wide} out to its sides and {@code tall} to its tips. */
    public static Path2D.Double diamond(double x, double y, double wide, double tall) {
        return polygon(new double[] {x, y - tall}, new double[] {x + wide, y}, new double[] {x, y + tall}, new double[] {x - wide, y});
    }

    /** The corners of a hexagon round {@code (x, y)}, the first {@code turn} radians round from its right, {@code tall} times as high as it is wide. */
    public static double[][] hexagon(double x, double y, double r, double turn, double tall) {
        double[][] corners = new double[6][];
        for (int i = 0; i < corners.length; i++) {
            double angle = Math.PI / 3 * i + turn;
            corners[i] = new double[] {x + Math.cos(angle) * r, y + Math.sin(angle) * r * tall};
        }
        return corners;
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
