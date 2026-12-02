package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.IceWakeDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * The Ice Wake on the ground round a frozen enemy, out to how far it chills: a hairline of frost over a faint halo, with
 * specks of ice lying on it. One kept picture per radius step, placed wherever the enemy froze.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class IceWakeArt {

    /** Radius steps a cell: a reach drawn to a step is within half a step of the figure it shows. */
    private static final int STEPS_PER_CELL = 16;
    private static final float HALO_CELLS = 0.12f;
    private static final float HALO_ALPHA = 0.14f;
    private static final float HAIRLINE_CELLS = 0.03f;
    private static final float HAIRLINE_ALPHA = 0.8f;
    private static final int SPECKS = 8;
    private static final float SPECK_CELLS = 0.05f;
    private static final float SPECK_ALPHA = 0.9f;
    /** The specks turn a little off the compass, so none sits square on the enemy's own axes. */
    private static final double SPECK_TURN = 0.2;

    private IceWakeArt() {
    }

    private record Look(int radiusSteps, float unit) {
    }

    static void paint(Graphics2D g2, IceWakeDraw wake) {
        float unit = wake.unit();
        int steps = Math.round(wake.radius() / unit * STEPS_PER_CELL);
        if (steps <= 0) {
            return;
        }
        float radius = steps * unit / STEPS_PER_CELL;
        Stamps.paint(g2, new Look(steps, unit), wake.centerX(), wake.centerY(), radius + HALO_CELLS * unit,
                g -> draw(g, radius, unit));
    }

    private static void draw(Graphics2D g, float radius, float unit) {
        Color frost = EffectLooks.color(EffectLook.FROST);
        Ellipse2D ring = new Ellipse2D.Float(-radius, -radius, radius * 2, radius * 2);
        g.setStroke(new BasicStroke(HALO_CELLS * unit));
        g.setColor(ColorAlpha.withAlpha(frost, Math.round(255 * HALO_ALPHA)));
        g.draw(ring);
        g.setStroke(new BasicStroke(Math.max(1f, HAIRLINE_CELLS * unit)));
        g.setColor(ColorAlpha.withAlpha(frost, Math.round(255 * HAIRLINE_ALPHA)));
        g.draw(ring);
        g.setColor(ColorAlpha.withAlpha(EffectLooks.tone(EffectLook.FROST, 0), Math.round(255 * SPECK_ALPHA)));
        float speck = SPECK_CELLS * unit;
        for (int i = 0; i < SPECKS; i++) {
            double angle = i * Math.TAU / SPECKS + SPECK_TURN;
            float x = (float) (Math.cos(angle) * radius);
            float y = (float) (Math.sin(angle) * radius);
            Path2D.Float chip = new Path2D.Float();
            chip.moveTo(x, y - speck);
            chip.lineTo(x + speck * 0.5f, y);
            chip.lineTo(x, y + speck * 0.6f);
            chip.lineTo(x - speck * 0.5f, y);
            chip.closePath();
            g.fill(chip);
        }
    }
}
