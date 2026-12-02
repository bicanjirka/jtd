package td.ui.paint;

import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;

/**
 * What lies flat on the ground, the board's plane, never tilted: a ring (a hairline over a faint halo of its colour), a
 * field (fainter in its middle, stronger toward its soft edge, a hairline round it) and a scorch (darkest in its
 * middle, soft at its edge). Each is a kept picture per colour, radius step and zoom; how strong it shows is the
 * composite's, never part of the picture, so a mark that fades walks no new pictures.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GroundMarks {

    /** Radius steps a cell: a reach drawn to a step is within half a step of the figure it shows. */
    private static final int STEPS_PER_CELL = 16;
    private static final float HALO_WIDTH = 0.06f;
    private static final float HAIRLINE_WIDTH = 0.014f;
    /** In device pixels: a hairline thinner than one breaks up at a low zoom. */
    private static final float HAIRLINE_LEAST = 1f;
    private static final float HALO_LEAST = 2.5f;
    private static final float HALO_ALPHA = 0.14f;
    /** Room round a mark's radius for its halo at any zoom, in cells. */
    private static final float HALO_PAD = 0.1f;
    private static final float HAIRLINE_ALPHA = 0.85f;
    private static final float FIELD_RIM = 0.96f;
    private static final float FIELD_RIM_ALPHA = 0.7f;
    private static final float FIELD_RIM_PALE = 0.25f;
    private static final float[] FIELD_STOPS = {0f, 0.7f, 0.93f, 1f};
    private static final float[] FIELD_ALPHAS = {0.3f, 0.55f, 0.8f, 0f};
    private static final float[] SCORCH_STOPS = {0f, 0.55f, 1f};
    private static final float[] SCORCH_ALPHAS = {1f, 0.7f, 0f};

    private enum Kind {
        RING,
        FIELD,
        SCORCH
    }

    private record Look(Kind kind, int rgb, int radiusSteps, int scale) {
    }

    private GroundMarks() {
    }

    /** A hairline ring of {@code color} {@code radiusCells} round {@code x, y}, over a faint halo of its colour. */
    public static void ring(Graphics2D g2, float x, float y, float radiusCells, int scale, Color color, float alpha) {
        place(g2, Kind.RING, x, y, radiusCells, scale, color, alpha);
    }

    /**
     * A ring as {@link #ring} draws it, stroked live rather than kept: for the one reach a board shows at a time, whose
     * picture would be large and is seldom placed twice.
     */
    public static void reach(Graphics2D g2, float x, float y, float radiusCells, int scale, Color color, float alpha) {
        if (radiusCells <= 0f || alpha <= 0f) {
            return;
        }
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        g2.translate(x, y);
        hairline(g2, radiusCells * scale, scale, new Color(color.getRGB() & 0xffffff), 1f);
        g2.translate(-x, -y);
        g2.setComposite(composite);
    }

    /** A field of {@code color} {@code radiusCells} round {@code x, y}: faint in its middle, a hairline at its edge. */
    public static void field(Graphics2D g2, float x, float y, float radiusCells, int scale, Color color, float alpha) {
        place(g2, Kind.FIELD, x, y, radiusCells, scale, color, alpha);
    }

    /** A scorch of {@code color} {@code radiusCells} round {@code x, y}: darkest in its middle, soft at its edge. */
    public static void scorch(Graphics2D g2, float x, float y, float radiusCells, int scale, Color color, float alpha) {
        place(g2, Kind.SCORCH, x, y, radiusCells, scale, color, alpha);
    }

    private static void place(Graphics2D g2, Kind kind, float x, float y, float radiusCells, int scale, Color color,
            float alpha) {
        int steps = Math.round(radiusCells * STEPS_PER_CELL);
        if (steps <= 0 || alpha <= 0f) {
            return;
        }
        float radius = (float) steps / STEPS_PER_CELL * scale;
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, new Look(kind, color.getRGB() & 0xffffff, steps, scale), x, y, radius + scale * HALO_PAD,
                g -> draw(g, kind, radius, scale, new Color(color.getRGB() & 0xffffff)));
        g2.setComposite(composite);
    }

    private static void draw(Graphics2D g, Kind kind, float radius, int scale, Color color) {
        switch (kind) {
            case RING -> hairline(g, radius, scale, color, 1f);
            case FIELD -> {
                g.setPaint(new RadialGradientPaint(0f, 0f, radius, FIELD_STOPS, tones(color, FIELD_ALPHAS),
                        MultipleGradientPaint.CycleMethod.NO_CYCLE));
                g.fill(disc(radius));
                hairline(g, radius * FIELD_RIM, scale, Tones.toward(color, Color.WHITE, FIELD_RIM_PALE), FIELD_RIM_ALPHA);
            }
            case SCORCH -> {
                g.setPaint(new RadialGradientPaint(0f, 0f, radius, SCORCH_STOPS, tones(color, SCORCH_ALPHAS)));
                g.fill(disc(radius));
            }
        }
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

    private static Color[] tones(Color color, float[] alphas) {
        Color[] tones = new Color[alphas.length];
        for (int i = 0; i < alphas.length; i++) {
            tones[i] = ColorAlpha.withAlpha(color, Math.round(255 * alphas[i]));
        }
        return tones;
    }

    private static Ellipse2D.Float disc(float radius) {
        return new Ellipse2D.Float(-radius, -radius, radius * 2, radius * 2);
    }
}
