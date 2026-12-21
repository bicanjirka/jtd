package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.IceWakeDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * The Ice Wake: frost lying on the ground round a frozen enemy, in the tone of its ice. A faint sheet out to how far it
 * chills, its rim broken as ice breaks, and spikes of rime grown in from the rim, which leave the enemy's own ice the
 * one thing in the middle. One kept picture per radius step, ice and lie, placed wherever the enemy froze.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class IceWakeArt {

    /** Radius steps a cell: a reach drawn to a step is within half a step of the figure it shows. */
    private static final int STEPS_PER_CELL = 16;
    /** How many ways the rime may lie: neighbours differ, and each is one kept picture more. */
    private static final int LIES = 3;
    private static final int CORNERS = 30;
    /** A corner of the rim lies this share of the radius inside the reach at most. */
    private static final double NOTCH = 0.05;
    private static final double SHEET_LIGHT = 0.2;
    private static final int SHEET_ALPHA = 20;
    private static final float RIM_CELLS = 0.03f;
    private static final int RIM_ALPHA = 95;
    /** Rime grows in clumps round the rim, a few spikes each, the clumps spread unevenly so no dial forms. */
    private static final int CLUMPS = 3;
    private static final int CLUMP_SPIKES = 3;
    private static final double CLUMP_SPREAD = 0.42;
    /** A spike reaches in from the rim between these shares of the radius, and is this wide at its root, in cells. */
    private static final double SHORTEST = 0.12;
    private static final double LONGEST = 0.34;
    private static final double SPIKE_CELLS = 0.05;
    private static final int SPIKE_ALPHA = 175;
    private static final double LIT = 0.5;
    private static final double SHADED = 0.3;

    private IceWakeArt() {
    }

    private record Look(int radiusSteps, float unit, EffectLook ice, int lie) {
    }

    static void paint(Graphics2D g2, IceWakeDraw wake) {
        float unit = wake.unit();
        int steps = Math.round(wake.radius() / unit * STEPS_PER_CELL);
        if (steps <= 0) {
            return;
        }
        Look look = new Look(steps, unit, wake.ice(), Math.floorMod(wake.variant(), LIES));
        float radius = steps * unit / STEPS_PER_CELL;
        Stamps.paint(g2, look, wake.centerX(), wake.centerY(), radius + RIM_CELLS * unit, g -> draw(g, look, radius));
    }

    private static void draw(Graphics2D g, Look look, float radius) {
        Color ice = EffectLooks.color(look.ice());
        Path2D.Double sheet = sheet(radius, look.lie());
        g.setColor(ColorAlpha.withAlpha(BeingPainter.mix(ice, Color.WHITE, SHEET_LIGHT), SHEET_ALPHA));
        g.fill(sheet);
        g.setStroke(new BasicStroke(Math.max(1f, RIM_CELLS * look.unit()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(BeingPainter.mix(ice, Color.WHITE, LIT), RIM_ALPHA));
        g.draw(sheet);
        Color lit = ColorAlpha.withAlpha(BeingPainter.mix(ice, Color.WHITE, LIT), SPIKE_ALPHA);
        Color shaded = ColorAlpha.withAlpha(BeingPainter.mix(ice, Color.BLACK, SHADED), SPIKE_ALPHA);
        double wide = SPIKE_CELLS * look.unit();
        int spikes = CLUMPS * CLUMP_SPIKES;
        for (int i = 0; i < spikes; i++) {
            int clump = i / CLUMP_SPIKES;
            double middle = (clump + 0.6 * TowerLifeArt.hash(look.lie(), clump)) / CLUMPS * 2 * Math.PI;
            double angle = middle + (TowerLifeArt.hash(look.lie(), i + spikes) - 0.5) * CLUMP_SPREAD * 2;
            // The middle spike of a clump is its longest: rime grows out from where it took hold.
            double grown = i % CLUMP_SPIKES == 1 ? 1 : TowerLifeArt.hash(look.lie(), i + 2 * spikes) * 0.6;
            double reach = radius * (SHORTEST + (LONGEST - SHORTEST) * grown);
            double root = radius * (1 - NOTCH / 2);
            spike(g, angle, root, root - reach, wide, lit, shaded);
        }
    }

    /** The sheet's edge: its corners on the reach or a little inside it, unevenly, as ice breaks. */
    private static Path2D.Double sheet(double radius, int lie) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < CORNERS; i++) {
            double angle = (i + 0.4 * TowerLifeArt.hash(lie + LIES, i)) / CORNERS * 2 * Math.PI;
            double far = radius * (1 - NOTCH * TowerLifeArt.hash(lie + 2 * LIES, i));
            double x = Math.cos(angle) * far;
            double y = Math.sin(angle) * far;
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        return path;
    }

    /** One spike from {@code root} in to {@code tip} along {@code angle}, split down its ridge into a lit and a shaded half. */
    private static void spike(Graphics2D g, double angle, double root, double tip, double wide, Color lit, Color shaded) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double[] from = {cos * root, sin * root};
        double[] to = {cos * tip, sin * tip};
        double[] left = {cos * root - sin * wide, sin * root + cos * wide};
        double[] right = {cos * root + sin * wide, sin * root - cos * wide};
        g.setColor(lit);
        g.fill(FlatShapes.polygon(from, left, to));
        g.setColor(shaded);
        g.fill(FlatShapes.polygon(from, right, to));
    }
}
