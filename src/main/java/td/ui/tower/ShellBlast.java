package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.render.BlastDraw;
import td.ui.render.EffectLook;

import java.awt.geom.Rectangle2D;
import java.util.function.Consumer;

/**
 * One shell's blast for its art to draw, in cells round its ground point: the pen it is drawn with, the share {@code f} of
 * its life gone, its radii and its seed.
 */
record ShellBlast(BlastPen pen, double f, double core, double edge, int seed) {

    /** How far past its edge what a blast lays on the ground reaches. */
    private static final double MARGIN = 0.1;

    static ShellBlast of(BlastPen pen, BlastDraw b) {
        return new ShellBlast(pen, Easing.clamp01(b.progress()), b.core() / b.unit(), b.edge() / b.unit(), b.seed());
    }

    /** Chance number {@code i} of this blast, from 0 to 1. */
    double chance(int i) {
        return Noise.of(this.seed, i);
    }

    double between(double from, double to, int i) {
        return from + (to - from) * this.chance(i);
    }

    /** Which way round this blast lies, 1 or -1. */
    int side() {
        return (this.seed & 1) == 0 ? 1 : -1;
    }

    /** What is hit so far, {@code front} out: the ground to the edge, and the core within it. */
    void struck(double front, EffectLook ground, double strength, EffectLook within, double withinStrength) {
        this.pen.disc(front, ground, strength);
        this.pen.disc(Math.min(front, this.core), within, withinStrength);
    }

    /** Paints what lies on the ground as one picture, {@code left} of it still there. */
    void lying(double left, Consumer<ShellBlast> painting) {
        if (left >= 1) {
            painting.accept(this);
        } else if (left > 0) {
            double out = this.edge + MARGIN;
            ThinningLayer.fade(this.pen.g(), new Rectangle2D.Double(-out, -out, out * 2, out * 2), left,
                    layer -> painting.accept(new ShellBlast(new BlastPen(layer), this.f, this.core, this.edge, this.seed)));
        }
    }
}
