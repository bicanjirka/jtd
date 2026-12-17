package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;

import java.awt.Color;
import java.awt.geom.Path2D;

/**
 * A Heavy that bursts into iron: a star of hot streaks shot out from its middle, a blade of iron at the tip of each. The
 * blades bury themselves in the ground round the core and out to the very edge, all pointing away from the burst, and the
 * star stays burnt into the ground behind them.
 */
final class ShrapnelBlastArt {

    private static final int BLADES = 20;

    private static final Beat REACHES = new Beat(0, 0.26);
    private static final Beat FLIES = new Beat(0, 0.3);
    private static final Beat STREAKS_COOL = new Beat(0.12, 0.5);
    private static final Beat IRON_COOLS = new Beat(0.1, 0.45);
    private static final Beat BLADES_SINK = new Beat(0.46, 0.66);
    private static final Beat GROUND_GOES = new Beat(0.6, 0.95);

    private final ShellBlast b;

    private ShrapnelBlastArt(ShellBlast b) {
        this.b = b;
    }

    static void ground(ShellBlast blast) {
        blast.lying(GROUND_GOES.left(blast.f()), b -> new ShrapnelBlastArt(b).lying());
    }

    static void standing(ShellBlast b) {
        ShrapnelBlastArt art = new ShrapnelBlastArt(b);
        if (art.flying()) {
            art.blades();
        }
    }

    /** What was hit, the star of streaks over it, and the blades once they have stuck. */
    private void lying() {
        double front = this.b.edge() * (0.2 + 0.8 * REACHES.thrown(this.b.f()));
        this.b.struck(front, EffectLook.BLAST_REACH, 0.42, EffectLook.BLAST_SCORCH, 0.9);
        this.b.pen().ring(front, 0.05, BlastPen.through(this.b.f() * 0.9, FireballArt.COOLING), 0.85);
        this.star();
        if (!this.flying()) {
            this.blades();
        }
    }

    private boolean flying() {
        return this.b.f() < FLIES.to();
    }

    /** The streaks, each from the middle to its blade: white-hot, then burnt into the ground. */
    private void star() {
        Path2D.Double outer = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double inner = new Path2D.Double(Path2D.WIND_NON_ZERO);
        double cooled = STREAKS_COOL.even(this.b.f());
        for (int i = 0; i < BLADES; i++) {
            double tip = this.flown(i) * 0.98;
            double wide = (0.1 + 0.12 * this.b.chance(i + 20)) * (1 - 0.35 * cooled);
            outer.append(wedge(this.angle(i), tip, wide), false);
            if (cooled < 1) {
                inner.append(wedge(this.angle(i), tip * (0.75 - 0.55 * cooled), wide * 0.5 * (1 - cooled)), false);
            }
        }
        Color burnt = BeingPainter.mix(BlastPen.through(0.3 + this.b.f() * 0.9, FireballArt.COOLING), BlastPen.color(EffectLook.BLAST_SCORCH), cooled);
        this.b.pen().fill(outer, burnt, 1);
        this.b.pen().fill(inner, BlastPen.through(this.b.f() * 0.8, FireballArt.COOLING), 1);
    }

    /** Every blade, the light from up and to the left on one of its two faces; they sink along their own way. */
    private void blades() {
        Path2D.Double dark = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double lit = new Path2D.Double(Path2D.WIND_NON_ZERO);
        double k = FLIES.even(this.b.f());
        double above = 1 - BLADES_SINK.gone(this.b.f());
        for (int i = 0; i < BLADES && above > 0; i++) {
            double length = 0.36 + 0.22 * this.b.chance(i + 40);
            double cos = Math.cos(this.angle(i));
            double sin = Math.sin(this.angle(i));
            double lift = 2 * this.b.chance(i + 60) * k * (1 - k);
            double wide = length * 0.26 * (0.5 + 0.5 * above);
            double tip = this.flown(i);
            double widest = tip - length * 0.35 * above;
            double back = tip - length * above;
            double[] left = {cos * widest - sin * wide, sin * widest + cos * wide - lift};
            double[] right = {cos * widest + sin * wide, sin * widest - cos * wide - lift};
            double[] head = {cos * tip, sin * tip - lift};
            double[] foot = {cos * back, sin * back - lift};
            dark.append(FlatShapes.polygon(head, left, foot, right), false);
            lit.append(FlatShapes.polygon(head, left[0] + left[1] < right[0] + right[1] ? left : right, foot), false);
        }
        double hot = IRON_COOLS.left(this.b.f());
        this.b.pen().fill(dark, BeingPainter.mix(BlastPen.color(EffectLook.SHRAPNEL_IRON_DARK), BlastPen.color(EffectLook.BLAST_FIRE), hot), 1);
        this.b.pen().fill(lit, BeingPainter.mix(BlastPen.color(EffectLook.SHRAPNEL_IRON), BlastPen.color(EffectLook.BLAST_FIRE_CORE), hot), 1);
    }

    private double angle(int i) {
        return (i + 0.6 * (this.b.chance(i) - 0.5)) * Math.PI * 2 / BLADES + this.b.chance(3) * 6;
    }

    /** How far blade {@code i} lands: every other one at the very edge, the rest round the core. */
    private double far(int i) {
        return i % 2 == 0 ? this.b.edge() * (0.97 + 0.03 * this.b.chance(i + 10))
                : this.b.core() + (this.b.edge() - this.b.core()) * (0.1 + 0.5 * this.b.chance(i + 10));
    }

    private double flown(int i) {
        return this.far(i) * (0.2 + 0.8 * FLIES.thrown(this.b.f()));
    }

    private static Path2D.Double wedge(double angle, double to, double wide) {
        double nx = -Math.sin(angle) * wide;
        double ny = Math.cos(angle) * wide;
        double[] widest = BlastShapes.at(angle, to * 0.3);
        return FlatShapes.polygon(new double[] {0, 0}, new double[] {widest[0] + nx, widest[1] + ny}, BlastShapes.at(angle, to),
                new double[] {widest[0] - nx, widest[1] - ny});
    }
}
