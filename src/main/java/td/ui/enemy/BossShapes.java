package td.ui.enemy;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** The shapes a boss's art alone is cut from. */
final class BossShapes {

    private BossShapes() {
    }

    /** A stroke {@code width} board pixels wide, never thinner than one pixel of the device {@code g2} paints on. */
    static float stroke(Graphics2D g2, float width) {
        return (float) Math.max(width, 1.0 / Math.max(1e-6, g2.getTransform().getScaleX()));
    }

    /**
     * A band along {@code line}, {@code half} as wide to either side of each of its points, wound as
     * {@link AuraShapes#addPool} is, so one path may hold both.
     */
    static Path2D.Double band(double[][] line, double[] half) {
        double[][] corners = new double[line.length * 2][];
        for (int i = 0; i < line.length; i++) {
            double[] before = line[Math.max(0, i - 1)];
            double[] after = line[Math.min(line.length - 1, i + 1)];
            double length = Math.max(1e-6, Math.hypot(after[0] - before[0], after[1] - before[1]));
            double nx = -(after[1] - before[1]) / length * half[i];
            double ny = (after[0] - before[0]) / length * half[i];
            corners[i] = new double[] {line[i][0] - nx, line[i][1] - ny};
            corners[corners.length - 1 - i] = new double[] {line[i][0] + nx, line[i][1] + ny};
        }
        return FlatShapes.polygon(corners);
    }

    /**
     * A jagged outline on the ground round ({@code x, y}): {@code points} tips about {@code reach} out, the notches
     * between them {@code notch} of the way.
     */
    static Path2D.Double jagged(double x, double y, double reach, int points, double notch) {
        double[][] corners = new double[points * 2][];
        for (int i = 0; i < corners.length; i++) {
            double out = reach * (i % 2 == 0 ? 0.75 + 0.25 * Noise.of(i) : notch * (0.85 + 0.3 * Noise.of(i)));
            double angle = (i + 0.5 * Noise.of(i + 40)) * EnemyEffects.TAU / corners.length;
            corners[i] = new double[] {x + Math.cos(angle) * out, y + Math.sin(angle) * out * 0.72};
        }
        return FlatShapes.polygon(corners);
    }
}
