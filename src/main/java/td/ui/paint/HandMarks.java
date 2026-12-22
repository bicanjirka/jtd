package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * What the player's hand marks on the ground of a tower, in the lines a spell is aimed with ({@link HandPen}): how far it
 * reaches, and the foot it stands on or would stand on. Each is a kept picture, whole or broken.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class HandMarks {

    /** A reach shows a figure the player decides on: within a quarter pixel at any zoom. */
    private static final int REACH_STEPS_PER_CELL = 128;
    private static final int FOOT_STEPS_PER_CELL = 64;
    private static final float FOOT_FIELD_ALPHA = 0.14f;
    private static final int SIDES = 8;

    private record ReachLook(int rgb, boolean whole, int radiusSteps, int scale) {
    }

    private record FootLook(int rgb, boolean whole, int radiusSteps, int scale) {
    }

    private HandMarks() {
    }

    /** A tower's reach, {@code radiusCells} round {@code x, y}: one ring, broken where no tower would stand. */
    public static void reach(Graphics2D g2, float x, float y, float radiusCells, int scale, Color ink, boolean whole) {
        int steps = Math.round(radiusCells * REACH_STEPS_PER_CELL);
        if (steps <= 0) {
            return;
        }
        float radius = (float) steps / REACH_STEPS_PER_CELL * scale;
        double pad = scale * HandPen.HALO;
        Stamps.paintRing(g2, new ReachLook(ink.getRGB(), whole, steps, scale), x, y, radius - pad, radius + pad, g ->
                HandPen.of(g, scale).line(g, new Ellipse2D.Float(-radius, -radius, radius * 2, radius * 2), ink, whole, 1f));
    }

    /** The eight-sided foot of a tower round {@code x, y}, {@code radiusCells} out to its corners, over a faint field. */
    public static void foot(Graphics2D g2, float x, float y, double radiusCells, int scale, Color ink, boolean whole) {
        int steps = (int) Math.round(radiusCells * FOOT_STEPS_PER_CELL);
        double radius = (double) steps / FOOT_STEPS_PER_CELL * scale;
        Stamps.paint(g2, new FootLook(ink.getRGB(), whole, steps, scale), x, y, radius + scale * HandPen.HALO, g -> {
            Stroke kept = g.getStroke();
            Path2D.Double foot = eightSided(radius);
            g.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * FOOT_FIELD_ALPHA)));
            g.fill(foot);
            HandPen.of(g, scale).line(g, foot, ink, whole, 1f);
            g.setStroke(kept);
        });
    }

    /** The outline of a tower's foot round the pen's origin, {@code radius} out to its corners, a side toward the viewer. */
    public static Path2D.Double eightSided(double radius) {
        double[][] corners = new double[SIDES][];
        for (int i = 0; i < SIDES; i++) {
            double angle = 2 * Math.PI * (i + 0.5) / SIDES;
            corners[i] = new double[] {Math.cos(angle) * radius, Math.sin(angle) * radius};
        }
        return FlatShapes.polygon(corners);
    }
}
