package td.ui.enemy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** The flat shapes bosses' auras are cut from; those of one tone are gathered in one path and filled at once. */
final class AuraShapes {

    private AuraShapes() {
    }

    static Path2D.Double path() {
        return new Path2D.Double(Path2D.WIND_NON_ZERO);
    }

    static void fill(Graphics2D g2, Color color, double alpha, Shape shape) {
        if (alpha > 0.004) {
            g2.setColor(EnemyEffects.faded(color, Math.min(1, alpha)));
            g2.fill(shape);
        }
    }

    /** The point {@code far} from ({@code x, y}) along {@code angle}. */
    static double[] round(double x, double y, double angle, double far) {
        return new double[] {x + Math.cos(angle) * far, y + Math.sin(angle) * far};
    }

    /** Adds the polygon through {@code corners}. */
    static void add(Path2D into, double[]... corners) {
        into.moveTo(corners[0][0], corners[0][1]);
        for (int i = 1; i < corners.length; i++) {
            into.lineTo(corners[i][0], corners[i][1]);
        }
        into.closePath();
    }

    /** Adds a kite along {@code angle} from {@code from} to {@code to} out, widest, {@code wide} across, {@code at} of the way. */
    static void addKite(Path2D into, double x, double y, double angle, double from, double to, double wide, double at) {
        double[] middle = round(x, y, angle, from + (to - from) * at);
        double nx = -Math.sin(angle) * wide / 2;
        double ny = Math.cos(angle) * wide / 2;
        add(into, round(x, y, angle, from), new double[] {middle[0] + nx, middle[1] + ny}, round(x, y, angle, to),
                new double[] {middle[0] - nx, middle[1] - ny});
    }

    static void addDisc(Path2D into, double x, double y, double r) {
        if (r > 0) {
            into.append(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2), false);
        }
    }

    /** A star of {@code points} tips {@code r} out, {@code waist} of that between them. */
    static Path2D.Double star(double x, double y, double r, double waist, int points, double turn) {
        double[][] corners = new double[points * 2][];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = round(x, y, turn + i * Math.PI / points, i % 2 == 0 ? r : r * waist);
        }
        Path2D.Double path = path();
        add(path, corners);
        return path;
    }
}
