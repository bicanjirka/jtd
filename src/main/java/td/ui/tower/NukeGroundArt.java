package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.render.EffectLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * What a Nuke does to the ground. A wall of fire runs out as far as the blast hits and stops there, marked by a ring, and
 * burns out from behind. The ground it leaves is burnt out to that same edge, coals glowing on it, and is the last of the
 * blast to go. Over the foot stands a low mound of fire.
 */
final class NukeGroundArt {

    private static final int LOBES = 22;
    private static final int NEAR_LOBES = 9;
    private static final int COALS = 15;
    /** How flat the standing mound lies against how wide it is, and how wide it is, in cells. */
    private static final double FLAT = 0.5;
    private static final double MOUND = 1.45;
    /** How far the wall's fire reaches of the way to the edge, its lobes filling the rest, and how high they are. */
    private static final double WALL = 0.93;
    private static final double WALL_LOBES = 0.045;
    /** A tone of the wall narrower than this share of the way out fades. */
    private static final double BAND_LEAST = 0.025;
    /** How far the lobes' swelling runs on over the blast, in radians. */
    private static final double BOILS = 10;
    /** The ring at the edge, in cells and at least in device pixels: a line, and while the shock is young a halo, both wider. */
    private static final double RING_HALO = 0.12;
    private static final double RING_HALO_LEAST = 2.5;
    private static final double RING_LINE = 0.045;
    private static final double SHOCK_WIDE = 0.3;

    private final BlastPen pen;
    private final NukeGrowth growth;
    private final int seed;

    NukeGroundArt(BlastPen pen, NukeGrowth growth, int seed) {
        this.pen = pen;
        this.growth = growth;
        this.seed = seed;
    }

    /** What lies on the ground, under everything that stands. */
    void lying() {
        NukeGrowth w = this.growth;
        double front = w.front();
        Ellipse2D.Double hit = new Ellipse2D.Double(-front, -front, front * 2, front * 2);
        this.pen.fill(hit, w.burntGround(), 0.66 * w.ground());
        this.coals();
        this.wall();
        double young = w.ringYoung();
        this.line(hit, RING_HALO + SHOCK_WIDE * young, RING_HALO_LEAST, BlastPen.color(EffectLook.BLAST_FIRE), 0.45 * young);
        this.line(hit, RING_LINE + SHOCK_WIDE * 0.35 * young, 1, w.ring(), 0.9 * w.ground());
    }

    /** The wall of fire: white-hot at its front, which the red behind it eats up until only burnt ground is left. */
    private void wall() {
        NukeGrowth w = this.growth;
        double reach = w.front() * WALL;
        this.band(reach, 1, w.wallFire(), 0, w.wallFront());
        this.band(reach, w.wallFire(), w.wallDeep(), 2, BlastPen.color(EffectLook.BLAST_FIRE));
        this.band(reach, w.wallDeep(), w.wallBurnt(), 4, BlastPen.color(EffectLook.BLAST_FIRE_DEEP));
    }

    /** One tone of the wall, from {@code outer} of the way out in to {@code inner} of it, gone as the two meet. */
    private void band(double reach, double outer, double inner, int kind, Color tone) {
        double there = this.growth.wall() * Easing.inOut((outer - inner) / BAND_LEAST);
        if (there > 0.01) {
            // A little under the next tone in, so no ground shows between the two.
            this.pen.fill(BlastShapes.ring(this.heap(reach * outer, reach * WALL_LOBES, 1, kind),
                    this.heap(reach * inner * 0.97, reach * WALL_LOBES * inner, 1, kind + 2)), tone, there);
        }
    }

    /** Coals left glowing on the burnt ground, small uneven patches, each dying in its own time. */
    private void coals() {
        NukeGrowth w = this.growth;
        for (int i = 0; i < COALS; i++) {
            double angle = i * 2.39996 + Noise.of(this.seed, 7) * 6;
            double far = w.edge() * 0.85 * Math.sqrt((i + 0.6) / COALS);
            double dies = w.coalDead(Noise.of(this.seed, i + 330));
            double r = w.cell() * (0.06 + 0.09 * Noise.of(this.seed, i + 300)) * (1 - 0.6 * dies);
            // The wall's fire lies over the rest of one it has not left yet.
            if (far - r * 4 > w.front() * WALL * w.wallBurnt()) {
                continue;
            }
            Path2D.Double patch = new Path2D.Double(Path2D.WIND_NON_ZERO);
            for (int part = 0; part < 3; part++) {
                double x = Math.cos(angle) * far + (part - 1) * r * 1.5;
                double y = Math.sin(angle) * far + (Noise.of(this.seed, i * 3 + part + 360) - 0.5) * r * 1.6;
                double size = r * (0.6 + 0.8 * Noise.of(this.seed, i * 3 + part + 500));
                patch.append(new Ellipse2D.Double(x - size * 1.4, y - size * 0.7, size * 2.8, size * 1.4), false);
            }
            this.pen.fill(patch, w.coal(), 0.85 * (1 - dies));
        }
    }

    private double moundWidth() {
        return MOUND * this.growth.cell() * this.growth.moundSpread();
    }

    private double moundLobe() {
        return 0.17 * this.moundWidth();
    }

    private Color moundRim() {
        return BeingPainter.mix(BeingPainter.mix(BlastPen.color(EffectLook.BLAST_FIRE_DEEP), BlastPen.color(EffectLook.BLAST_FIRE_HOT), Math.pow(this.growth.heat(), 3)),
                BlastPen.color(EffectLook.BLAST_SPENT), this.growth.cool());
    }

    /** The mound behind the stem: a deep red rim, a brighter middle, a hot heart. */
    void mound() {
        double cool = this.growth.cool();
        double wide = this.moundWidth();
        double lobe = this.moundLobe();
        double there = this.growth.mounded();
        double heart = wide * 0.34;
        this.pen.fill(this.heap(wide, lobe, FLAT, 0), this.moundRim(), there);
        this.pen.fill(this.heap(wide * 0.64, lobe * 0.8, FLAT, 2),
                BeingPainter.mix(BlastPen.color(EffectLook.BLAST_FIRE), BlastPen.color(EffectLook.NUKE_MOUND_MID_COOLED), cool), there);
        this.pen.fill(new Ellipse2D.Double(-heart, -heart * 0.6 - lobe * 0.5, heart * 2, heart * 1.2),
                BlastPen.color(EffectLook.BLAST_FIRE_HOT), 0.95 * (1 - cool) * there);
    }

    /** The mound's near lobes, over the foot of the stem. */
    void nearMound() {
        double wide = this.moundWidth();
        double lobe = this.moundLobe();
        Path2D.Double near = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < NEAR_LOBES; i++) {
            double a = Math.PI * (0.13 + 0.74 * i / (NEAR_LOBES - 1.0));
            double r = lobe * (1.05 + 0.5 * ((i * 0.53) % 1) + 0.18 * Math.sin(this.growth.rolled() * BOILS + i * 1.9));
            near.append(new Ellipse2D.Double(Math.cos(a) * wide * 0.9 - r * 1.4, Math.sin(a) * wide * 0.46 - r * 0.7, r * 2.8, r * 1.4),
                    false);
        }
        this.pen.fill(near, BeingPainter.mix(this.moundRim(), BlastPen.color(EffectLook.NUKE_MOUND_FRONT), 0.35 * Math.pow(1 - this.growth.heat(), 2)), this.growth.mounded());
    }

    private Path2D.Double heap(double radius, double high, double flat, int kind) {
        return BlastShapes.heap(radius, high, flat, LOBES, this.growth.rolled() * BOILS, kind);
    }

    private void line(Shape shape, double cells, double least, Color color, double alpha) {
        if (alpha > 0.01) {
            this.pen.g().setStroke(new BasicStroke((float) Math.max(least / this.pen.g().getTransform().getScaleX(), cells * this.growth.cell())));
            this.pen.g().setColor(ColorAlpha.faded(color, alpha));
            this.pen.g().draw(shape);
        }
    }
}
