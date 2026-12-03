package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.being.BeingStamps;
import td.ui.paint.EffectLooks;
import td.ui.paint.GroundMarks;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.StandingMotif;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Where an impact lands, for placing what it throws up and lays down: its ground point, a cell in pixels and the
 * board's light. What stands is a kept {@link BeingStamps} motif placed in cells round the ground point; what lies is a
 * kept {@link GroundMarks} mark. A mark that grows walks a few kept radii, never one a frame.
 */
final class ImpactSite {

    /** How many radii a growing mark walks from nothing to its full size. */
    static final int GROWTH_STEPS = 8;

    private final Graphics2D g2;
    private final double x;
    private final double y;
    private final double cell;
    private final int scale;
    private final SceneLight light;

    ImpactSite(Graphics2D g2, double x, double y, double cell, SceneLight light) {
        this.g2 = g2;
        this.x = x;
        this.y = y;
        this.cell = cell;
        this.scale = Math.max(1, (int) Math.round(cell));
        this.light = light;
    }

    /** {@code share} of a growth held to one of {@link #GROWTH_STEPS} steps, so what grows walks few pictures. */
    static double stepped(double share) {
        return Math.round(Math.clamp(share, 0, 1) * GROWTH_STEPS) / (double) GROWTH_STEPS;
    }

    /**
     * {@code motif}, {@code size} cells, in step {@code step} of {@code tone}: {@code along} cells across the board and
     * {@code down} cells down it from the ground point, {@code up} cells above the ground.
     */
    void stand(StandingMotif motif, EffectLook tone, int step, double along, double down, double up, double size,
            double alpha, int pose) {
        if (alpha <= 0 || size <= 0) {
            return;
        }
        BeingStamps.paint(this.g2, motif, tone, step, (float) (this.x + along * this.cell),
                (float) (this.y + (down - BeingPainter.LIFT * up) * this.cell), (float) size, this.scale, this.light,
                (float) Math.min(1, alpha), pose);
    }

    /** A hairline ring {@code radius} pixels round the ground point. */
    void ring(double radius, Color color, double alpha) {
        if (alpha > 0) {
            GroundMarks.ring(this.g2, (float) this.x, (float) this.y, (float) (radius / this.cell), this.scale, color,
                    (float) Math.min(1, alpha));
        }
    }

    void ring(double radius, EffectLook look, double alpha) {
        this.ring(radius, EffectLooks.color(look), alpha);
    }

    /** A soft mark {@code radius} pixels round the ground point, strongest in its middle: a scorch, or a glow's light. */
    void scorch(double radius, Color color, double alpha) {
        if (alpha > 0) {
            GroundMarks.scorch(this.g2, (float) this.x, (float) this.y, (float) (radius / this.cell), this.scale, color,
                    (float) Math.min(1, alpha));
        }
    }

    void scorch(double radius, EffectLook look, double alpha) {
        this.scorch(radius, EffectLooks.color(look), alpha);
    }

    /** A field {@code radius} pixels round the ground point: faint in its middle, a hairline at its edge. */
    void field(double radius, EffectLook look, double alpha) {
        if (alpha > 0) {
            GroundMarks.field(this.g2, (float) this.x, (float) this.y, (float) (radius / this.cell), this.scale,
                    EffectLooks.color(look), (float) Math.min(1, alpha));
        }
    }

    double cell() {
        return this.cell;
    }

    Graphics2D graphics() {
        return this.g2;
    }

    double x() {
        return this.x;
    }

    double y() {
        return this.y;
    }
}
