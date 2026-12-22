package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/**
 * What lies flat on the ground, the board's plane, never tilted: a ring, a hairline over a faint halo of its
 * colour. Each is a kept picture per colour, radius step and zoom; how strong it shows is the composite's, never part of the picture, so a mark that fades walks no new pictures.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GroundMarks {

    /** Radius steps a cell: a mark drawn to a step is within half a step of the figure it shows. */
    private static final int STEPS_PER_CELL = 16;
    /** A dead zone shows a figure the player decides on, so its step is finer: within a quarter pixel at any zoom. */
    private static final int DEAD_ZONE_STEPS_PER_CELL = 128;
    private static final float HALO_WIDTH = 0.06f;
    private static final float HAIRLINE_WIDTH = 0.014f;
    /** In device pixels: a hairline thinner than one breaks up at a low zoom. */
    private static final float HAIRLINE_LEAST = 1f;
    private static final float HALO_LEAST = 2.5f;
    private static final float HALO_ALPHA = 0.14f;
    /** Room round a mark's radius for its halo at any zoom, in cells. */
    private static final float HALO_PAD = 0.1f;
    private static final float HAIRLINE_ALPHA = 0.85f;

    private record RingLook(int rgb, int radiusSteps, int scale) {
    }

    private record DeadZoneLook(int floorArgb, int edgeArgb, int radiusSteps, int scale) {
    }

    private GroundMarks() {
    }

    /** A hairline ring of {@code color} {@code radiusCells} round {@code x, y}, over a faint halo of its colour. */
    public static void ring(Graphics2D g2, float x, float y, float radiusCells, int scale, Color color, float alpha) {
        int steps = Math.round(radiusCells * STEPS_PER_CELL);
        if (steps <= 0 || alpha <= 0f) {
            return;
        }
        float radius = (float) steps / STEPS_PER_CELL * scale;
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        double pad = scale * HALO_PAD;
        int rgb = color.getRGB() & 0xffffff;
        Stamps.paintRing(g2, new RingLook(rgb, steps, scale), x, y, radius - pad, radius + pad,
                g -> hairline(g, radius, scale, new Color(rgb), 1f));
        g2.setComposite(composite);
    }

    /**
     * Ground darkened by {@code floor} out to {@code radiusCells} round {@code x, y}, edged by a ring of {@code edge}: each
     * colour's alpha is how strong it shows.
     */
    public static void deadZone(Graphics2D g2, float x, float y, float radiusCells, int scale, Color floor, Color edge) {
        int steps = Math.round(radiusCells * DEAD_ZONE_STEPS_PER_CELL);
        if (steps <= 0) {
            return;
        }
        float radius = (float) steps / DEAD_ZONE_STEPS_PER_CELL * scale;
        Stamps.paint(g2, new DeadZoneLook(floor.getRGB(), edge.getRGB(), steps, scale), x, y,
                radius + scale * HALO_PAD, g -> {
                    g.setColor(floor);
                    g.fill(disc(radius));
                    hairline(g, radius, scale, new Color(edge.getRGB() & 0xffffff), edge.getAlpha() / 255f);
                });
    }

    private static void hairline(Graphics2D g, float radius, int scale, Color color, float alpha) {
        double device = Math.max(1e-6, g.getTransform().getScaleX());
        g.setStroke(new BasicStroke((float) Math.max(HALO_LEAST / device, scale * HALO_WIDTH)));
        g.setColor(ColorAlpha.withAlpha(color, Math.round(255 * alpha * HALO_ALPHA)));
        g.draw(disc(radius));
        g.setStroke(new BasicStroke((float) Math.max(HAIRLINE_LEAST / device, scale * HAIRLINE_WIDTH)));
        g.setColor(ColorAlpha.withAlpha(color, Math.round(255 * alpha * HAIRLINE_ALPHA)));
        g.draw(disc(radius));
    }

    private static Ellipse2D.Float disc(float radius) {
        return new Ellipse2D.Float(-radius, -radius, radius * 2, radius * 2);
    }
}
