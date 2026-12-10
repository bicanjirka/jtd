package td.ui.enemy;

import java.awt.geom.Path2D;

/** The shapes every boss's art is cut from. */
final class BossShapes {

    private BossShapes() {
    }

    static Path2D.Double polygon(double[]... corners) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(corners[0][0], corners[0][1]);
        for (int i = 1; i < corners.length; i++) {
            path.lineTo(corners[i][0], corners[i][1]);
        }
        path.closePath();
        return path;
    }

    /**
     * A jagged outline on the ground round ({@code x, y}): {@code points} tips about {@code reach} out, the notches
     * between them {@code notch} of the way.
     */
    static Path2D.Double jagged(double x, double y, double reach, int points, double notch) {
        double[][] corners = new double[points * 2][];
        for (int i = 0; i < corners.length; i++) {
            double out = reach * (i % 2 == 0 ? 0.75 + 0.25 * noise(i) : notch * (0.85 + 0.3 * noise(i)));
            double angle = (i + 0.5 * noise(i + 40)) * EnemyEffects.TAU / corners.length;
            corners[i] = new double[] {x + Math.cos(angle) * out, y + Math.sin(angle) * out * 0.72};
        }
        return polygon(corners);
    }

    /** A sliver from {@code (x0, y0)} to {@code (x1, y1)}, {@code wide} in its middle and sharp at both ends. */
    static Path2D.Double sliver(double x0, double y0, double x1, double y1, double wide) {
        double length = Math.max(1e-6, Math.hypot(x1 - x0, y1 - y0));
        double nx = -(y1 - y0) / length * wide / 2;
        double ny = (x1 - x0) / length * wide / 2;
        double mx = (x0 + x1) / 2;
        double my = (y0 + y1) / 2;
        return polygon(new double[] {x0, y0}, new double[] {mx + nx, my + ny}, new double[] {x1, y1},
                new double[] {mx - nx, my - ny});
    }

    /** A number from 0 to 1 that only {@code k} decides. */
    static double noise(int k) {
        double value = Math.sin(k * 12.9898 + 4.1) * 43758.5453;
        return value - Math.floor(value);
    }
}
