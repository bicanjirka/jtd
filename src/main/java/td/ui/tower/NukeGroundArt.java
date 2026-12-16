package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.Noise;
import td.ui.render.EffectLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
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
    /** How far out two lobes meet, against how high a lobe is. */
    private static final double VALLEY = 0.35;
    /** How much the mound's lobes are spread toward its sides, where a ring seen from above would crowd them. */
    private static final double SPREAD = 0.14;
    /** How far the lobes' swelling runs on over the blast, in radians. */
    private static final double BOILS = 10;
    /** The ring at the edge, in cells and at least in device pixels: a line, and while the shock is young a halo, both wider. */
    private static final double RING_HALO = 0.12;
    private static final double RING_HALO_LEAST = 2.5;
    private static final double RING_LINE = 0.045;
    private static final double SHOCK_WIDE = 0.3;

    private final Graphics2D g;
    private final NukeGrowth growth;
    private final int seed;

    NukeGroundArt(Graphics2D g, NukeGrowth growth, int seed) {
        this.g = g;
        this.growth = growth;
        this.seed = seed;
    }

    /** What lies on the ground, under everything that stands. */
    void lying() {
        NukeGrowth w = this.growth;
        double f = w.f();
        double front = w.front();
        Ellipse2D.Double hit = new Ellipse2D.Double(-front, -front, front * 2, front * 2);
        double lasts = 1 - Easing.inOut(0.9, 1, f);
        this.fill(hit, BeingPainter.mix(color(EffectLook.NUKE_UNDERSIDE), color(EffectLook.NUKE_SCORCH), 0.75 * Easing.inOut(0.2, 0.7, f)),
                0.66 * lasts);
        this.coals();
        this.wall();
        double young = 1 - Easing.inOut(0, 0.2, f);
        Color ring = BeingPainter.mix(BeingPainter.mix(Color.WHITE, color(EffectLook.NUKE_FIRE_HOT), f / 0.25),
                color(EffectLook.NUKE_FIRE_DEEP), (f - 0.25) / 0.6);
        this.line(hit, RING_HALO + SHOCK_WIDE * young, RING_HALO_LEAST, color(EffectLook.NUKE_FIRE), 0.45 * young);
        this.line(hit, RING_LINE + SHOCK_WIDE * 0.35 * young, 1, ring, 0.9 * lasts);
    }

    /** How much of the wall has burnt out from within, as a share of the way to its front. */
    private double burnt() {
        return 0.98 * Easing.out((this.growth.f() - 0.03) / 0.42);
    }

    /** The wall of fire: white-hot at its front, which the red behind it eats up until only burnt ground is left. */
    private void wall() {
        double f = this.growth.f();
        double reach = this.growth.front() * WALL;
        double fire = 0.82 + 0.18 * Easing.out((f - 0.1) / 0.26);
        double deep = 0.56 + 0.44 * Easing.out((f - 0.03) / 0.36);
        double there = 1 - Easing.inOut(0.38, 0.56, f);
        Color front = BeingPainter.mix(BeingPainter.mix(color(EffectLook.NUKE_FIRE_CORE), color(EffectLook.NUKE_FIRE_HOT), f / 0.16),
                color(EffectLook.NUKE_FIRE), (f - 0.2) / 0.2);
        this.band(reach, 1, fire, 0, front, there);
        this.band(reach, fire, deep, 2, color(EffectLook.NUKE_FIRE), there);
        this.band(reach, deep, this.burnt(), 4, color(EffectLook.NUKE_FIRE_DEEP), there);
    }

    /** One tone of the wall, from {@code outer} of the way out in to {@code inner} of it. */
    private void band(double reach, double outer, double inner, int kind, Color tone, double there) {
        if (inner < outer && there > 0.01) {
            Path2D.Double band = this.heap(reach * outer, reach * WALL_LOBES, 1, kind);
            band.setWindingRule(Path2D.WIND_EVEN_ODD);
            // A little under the next tone in, so no ground shows between the two.
            band.append(this.heap(reach * inner * 0.97, reach * WALL_LOBES * inner, 1, kind + 2), false);
            this.fill(band, tone, there);
        }
    }

    /** Coals left glowing on the burnt ground, small uneven patches, each dying in its own time. */
    private void coals() {
        NukeGrowth w = this.growth;
        for (int i = 0; i < COALS; i++) {
            double angle = i * 2.39996 + Noise.of(this.seed, 7) * 6;
            double far = w.edge() * 0.85 * Math.sqrt((i + 0.6) / COALS);
            double dies = Easing.inOut(0.45 + 0.25 * Noise.of(this.seed, i + 330), 0.98, w.f());
            double r = w.cell() * (0.06 + 0.09 * Noise.of(this.seed, i + 300)) * (1 - 0.6 * dies);
            if (far > w.front() * this.burnt()) {
                continue;
            }
            Path2D.Double patch = new Path2D.Double(Path2D.WIND_NON_ZERO);
            for (int part = 0; part < 3; part++) {
                double x = Math.cos(angle) * far + (part - 1) * r * 1.5;
                double y = Math.sin(angle) * far + (Noise.of(this.seed, i * 3 + part + 360) - 0.5) * r * 1.6;
                double size = r * (0.6 + 0.8 * Noise.of(this.seed, i * 3 + part + 500));
                patch.append(new Ellipse2D.Double(x - size * 1.4, y - size * 0.7, size * 2.8, size * 1.4), false);
            }
            this.fill(patch, BeingPainter.mix(color(EffectLook.NUKE_FIRE), color(EffectLook.NUKE_FIRE_DEEP), (w.f() - 0.3) * 2.5), 0.85 * (1 - dies));
        }
    }

    /** How much of the standing mound there is: it comes out of the flash and goes before the stem thins out. */
    private double mounded() {
        return Easing.inOut(0.02, 0.08, this.growth.f()) * (1 - Easing.inOut(0.55, 0.66, this.growth.f()));
    }

    private double moundWidth() {
        return MOUND * this.growth.cell() * Easing.out(this.growth.f() / 0.2) * (1 - 0.75 * Easing.inOut(0.3, 0.74, this.growth.f()));
    }

    private double moundLobe() {
        return 0.07 * this.growth.cell() + 0.12 * this.moundWidth();
    }

    private Color moundRim() {
        return BeingPainter.mix(BeingPainter.mix(color(EffectLook.NUKE_FIRE_DEEP), color(EffectLook.NUKE_FIRE_HOT), Math.pow(this.growth.heat(), 3)),
                color(EffectLook.NUKE_MOUND_COOLED), this.growth.cool());
    }

    /** The mound behind the stem: a deep red rim, a brighter middle, a hot heart. */
    void mound() {
        double cool = this.growth.cool();
        double wide = this.moundWidth();
        double lobe = this.moundLobe();
        double there = this.mounded();
        double heart = wide * 0.34;
        this.fill(this.heap(wide, lobe, FLAT, 0), this.moundRim(), there);
        this.fill(this.heap(wide * 0.64, lobe * 0.8, FLAT, 2),
                BeingPainter.mix(color(EffectLook.NUKE_FIRE), color(EffectLook.NUKE_MOUND_MID_COOLED), cool), there);
        this.fill(new Ellipse2D.Double(-heart, -heart * 0.6 - lobe * 0.5, heart * 2, heart * 1.2),
                color(EffectLook.NUKE_FIRE_HOT), 0.95 * (1 - cool) * there);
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
        this.fill(near, BeingPainter.mix(this.moundRim(), color(EffectLook.NUKE_MOUND_FRONT), 0.35 * (1 - Math.pow(this.growth.heat(), 3))), this.mounded());
    }

    /**
     * A heap {@code radius} wide and {@code flat} times as deep, its edge all lobes about {@code high}, wide ones standing
     * further out than narrow ones, that swell and sink in turn.
     */
    private Path2D.Double heap(double radius, double high, double flat, int kind) {
        double boil = this.growth.rolled() * BOILS + kind;
        double[] wide = new double[LOBES];
        double all = 0;
        for (int i = 0; i < LOBES; i++) {
            wide[i] = 0.5 + Noise.of(kind, i);
            all += wide[i];
        }
        Path2D.Double p = new Path2D.Double();
        double from = kind;
        double[] start = onEdge(radius, high * VALLEY, from, flat);
        p.moveTo(start[0], start[1]);
        for (int i = 0; i < LOBES; i++) {
            double across = wide[i] / all * Math.PI * 2;
            double swell = high * (0.3 + wide[i] + 0.2 * Math.sin(boil + i * 2.3));
            double[] out = onEdge(radius, swell, from + across * 0.2, flat);
            double[] back = onEdge(radius, swell, from + across * 0.8, flat);
            from += across;
            double[] valley = onEdge(radius, high * VALLEY, from, flat);
            p.curveTo(out[0], out[1], back[0], back[1], valley[0], valley[1]);
        }
        p.closePath();
        return p;
    }

    private static double[] onEdge(double radius, double out, double round, double flat) {
        double angle = round + SPREAD * 2 * (1 - flat) * Math.sin(2 * round);
        return new double[] {Math.cos(angle) * (radius + out), Math.sin(angle) * (radius * flat + out * (0.5 + 0.5 * flat))};
    }

    private void line(Shape shape, double cells, double least, Color color, double alpha) {
        if (alpha > 0.01) {
            this.g.setStroke(new BasicStroke((float) Math.max(least / this.g.getTransform().getScaleX(), cells * this.growth.cell())));
            this.g.setColor(ColorAlpha.faded(color, alpha));
            this.g.draw(shape);
        }
    }

    private void fill(Shape shape, Color color, double alpha) {
        if (alpha > 0.01) {
            this.g.setColor(ColorAlpha.faded(color, alpha));
            this.g.fill(shape);
        }
    }

    private static Color color(EffectLook look) {
        return EffectLooks.color(look);
    }
}
