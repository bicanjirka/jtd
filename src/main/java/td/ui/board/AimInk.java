package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.HandPen;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SpellLooks;
import td.ui.render.MarkerLook;
import td.ui.render.SpellLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * What every mark of an aim is painted with: the spell's own colour at its strongest, or, where a cast would land nothing,
 * the blocked placement's red, on a board of {@code scale} pixels a cell. An exact edge is always the hand's white.
 */
record AimInk(SpellLook spell, boolean valid, int scale) {

    /** The hand's own ink, and the blocked placement's where a cast would land nothing. */
    static final Color WHITE = MarkerLooks.color(MarkerLook.AIM);
    static final Color BLOCKED = MarkerLooks.color(MarkerLook.BLOCKED);
    /** In cells: how thick a rim is. */
    static final float RIM = 0.07f;
    /** The least a spell's colour is saturated and lit in an aim, so a pale spell's rim is still its own. */
    private static final float LEAST_SATURATION = 0.42f;
    private static final float LEAST_BRIGHTNESS = 0.95f;
    private static final int STEPS_PER_CELL = 128;
    private static final float GLOW_ALPHA = 0.32f;
    private static final int GLOW_STEPS = 16;

    /** The ground inside an outline within so far of it. */
    interface Band {
        Shape of(float width);
    }

    /** The colour its marks wear. */
    Color hue() {
        return this.valid ? hueOf(this.spell) : BLOCKED;
    }

    /** The same spell's ink wherever it lands. */
    AimInk landing() {
        return new AimInk(this.spell, true, this.scale);
    }

    /** The colour {@code spell}'s aim wears: its own at its strongest, so a pale one still tells it from the hand's white. */
    static Color hueOf(SpellLook spell) {
        Color own = SpellLooks.color(spell);
        float[] hsb = Color.RGBtoHSB(own.getRed(), own.getGreen(), own.getBlue(), null);
        return Color.getHSBColor(hsb[0], Math.max(hsb[1], LEAST_SATURATION), Math.max(hsb[2], LEAST_BRIGHTNESS));
    }

    /** {@code length} in the steps kept pictures are keyed by, and back. */
    int steps(float length) {
        return Math.max(1, Math.round(length / this.scale * STEPS_PER_CELL));
    }

    float pixels(int steps) {
        return (float) steps / STEPS_PER_CELL * this.scale;
    }

    HandPen pen(Graphics2D g2) {
        return HandPen.of(g2, this.scale);
    }

    /** The rim every reach wears: a glow fading in from {@code edge}, a heavy line in the spell's colour, the edge itself white. */
    void rim(Graphics2D g, Shape edge, float glow, Band band) {
        Color hue = this.hue();
        for (int i = 0; i < GLOW_STEPS; i++) {
            g.setColor(ColorAlpha.faded(hue, GLOW_ALPHA / GLOW_STEPS));
            g.fill(band.of(glow * (i + 1) / GLOW_STEPS));
        }
        this.edge(g, edge, band.of(this.scale * RIM));
    }

    /** A heavy line in the spell's colour over {@code within}, and the exact edge white. */
    void edge(Graphics2D g, Shape edge, Shape within) {
        g.setColor(ColorAlpha.faded(this.hue(), 0.95));
        g.fill(within);
        g.setStroke(new BasicStroke(this.pen(g).hair().getLineWidth()));
        g.setColor(WHITE);
        g.draw(edge);
    }

    /** What lies inside {@code outer} and not inside {@code inner}. */
    static Shape between(Shape outer, Shape inner) {
        Path2D.Float band = new Path2D.Float(Path2D.WIND_EVEN_ODD);
        band.append(outer, false);
        band.append(inner, false);
        return band;
    }

    static Ellipse2D.Float circle(float x, float y, float radius) {
        return new Ellipse2D.Float(x - radius, y - radius, 2 * radius, 2 * radius);
    }
}
