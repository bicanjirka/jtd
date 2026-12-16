package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.Noise;
import td.ui.render.EffectLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * The rolling puffs of a Nuke's mushroom, each in three flat tones. One of the cap's is born in the cloud's middle, comes
 * up hot at its crown, goes out and down over the dome, cooling, and curls in under the rim, where it is gone; the next is
 * already on its way. At the end they part, drift and shrink away, the outer ones first; they never turn see-through, which
 * would show one through the next.
 */
final class NukeCloudArt {

    private static final int PUFFS = 27;
    /**
     * The way of a puff, at even shares of its life: how far out from the cloud's middle and how large, in cap widths;
     * how far above the middle, in cap thicknesses; and how high it counts for its tone, from the cap's foot to its crown.
     */
    private static final double[][] WAY = {
            {0, 0, 0.1, 1}, {0.08, 0.28, 0.78, 1}, {0.29, 0.34, 0.57, 0.82}, {0.55, 0.36, 0.21, 0.5},
            {0.8, 0.355, -0.17, 0.2}, {0.75, 0.3, -0.48, 0.08}, {0.3, 0.12, -0.72, 0}};
    /** How far round to its back the cloud has puffs: those further round would be hidden by the ones before them. */
    private static final double BACK = 0.42;
    /** How many times a puff goes its way in one blast, most of it early. */
    private static final double TURNS = 1.25;
    /** How deep the cloud is against how far its puffs go out: the board is seen from above. */
    private static final double DEPTH = 0.63;
    /** When the first puff lets go, when the last is gone, and how long one takes to shrink away, as shares of the blast. */
    private static final double LETS_GO = 0.57;
    private static final double ALL_GONE = 0.91;
    private static final double SHRINKS_FOR = 0.2;
    /** The puffs the stem's fire climbs in, and how many times one goes up it in one blast. */
    private static final int CLIMBING = 10;
    private static final double CLIMBS = 1.6;

    /** One puff of radius 1, up and down flattened: all of it, its body lit up and to the left, the light on its top. */
    private static final Area WHOLE = new Area(new Ellipse2D.Double(-1, -0.9, 2, 1.8));
    private static final Area BODY = cut(WHOLE, new Ellipse2D.Double(-1.18, -1.2, 2.1, 1.85), true);
    private static final Area CREST = cut(WHOLE, new Ellipse2D.Double(-1.05, -1.25, 1.7, 1.25), true);
    /** What of each tone the next leaves to be seen, and a little under it: filling less than all of it costs less. */
    private static final Shape SHADED = new Path2D.Double(cut(WHOLE, new Ellipse2D.Double(-1.14, -1.16, 2.02, 1.77), false));
    private static final Shape LIT = new Path2D.Double(cut(BODY, new Ellipse2D.Double(-1.01, -1.21, 1.62, 1.17), false));
    private static final Shape TOP = new Path2D.Double(CREST);

    private final Graphics2D g;
    private final NukeGrowth growth;
    private final int seed;

    NukeCloudArt(Graphics2D g, NukeGrowth growth, int seed) {
        this.g = g;
        this.growth = growth;
        this.seed = seed;
    }

    /** The cap round its middle: the youngest puffs, at its crown, before those lower on the dome. */
    void cap() {
        double first = Noise.of(this.seed, 3) + TURNS * this.growth.rolled();
        int youngest = (int) Math.ceil(PUFFS * (1 - (first - Math.floor(first)))) % PUFFS;
        for (int i = 0; i < PUFFS; i++) {
            int number = (youngest + i) % PUFFS;
            double way = first + (double) number / PUFFS;
            this.rolling(number + (int) Math.floor(way) * PUFFS, way - Math.floor(way));
        }
    }

    /** The {@code number}th puff the cap has had, {@code share} of its way gone. */
    private void rolling(int number, double share) {
        NukeGrowth w = this.growth;
        // Turning by the golden ratio, puffs one after another never come up on the same side.
        double round = number * 0.618034 + Noise.of(this.seed, 5);
        double angle = -BACK + (Math.PI + 2 * BACK) * (round - Math.floor(round));
        double size = along(share, 1) * (0.86 + 0.3 * Noise.of(this.seed, number + 20));
        double out = along(share, 0);
        double x = Math.cos(angle) * out;
        double y = -along(share, 2) + Math.sin(angle) * out * DEPTH;
        double gone = Easing.inOut((w.f() - LETS_GO - (ALL_GONE - LETS_GO - SHRINKS_FOR) * (1 - share)) / SHRINKS_FOR);
        double drift = Math.pow(Easing.clamp01((w.f() - LETS_GO) / (1 - LETS_GO)), 1.6);
        x += (Math.cos(angle) * (0.15 + out) * 0.75 + 0.1) * drift;
        y += (Math.sin(angle) * out * 0.35 - 0.25 - 0.3 * Noise.of(this.seed, number + 60)) * drift;
        this.puff(w.lean() + x * w.capWidth(), -w.capHeight() + y * w.capThickness(), size * w.capWidth() * (1 - gone * gone),
                along(share, 3), 1 - share, 1);
    }

    /** The puffs going up the stem, seen at its sides: from {@code foot} above the ground, {@code wide}, to the cap, {@code left} of their size. */
    void climbing(double foot, double wide, double left, double alpha) {
        NukeGrowth w = this.growth;
        double top = w.capHeight() - w.capThickness() * 0.3;
        for (int i = 0; i < CLIMBING; i++) {
            double way = (double) i / CLIMBING + CLIMBS * w.rolled();
            double share = way - Math.floor(way);
            int side = i % 2 == 0 ? -1 : 1;
            double half = wide * (0.62 - 0.36 * Math.sin(Math.PI * Math.min(1, share * 1.25)));
            double r = wide * (0.5 - 0.14 * share) * Math.min(1, Math.min(share, 1 - share) * 5);
            this.puff(w.lean() * share * share + side * half, -foot - (top - foot) * share, r * 1.25 * left, 0.05 + 0.1 * share, 0.6, alpha);
        }
    }

    /**
     * One puff {@code r} large round {@code x, y}: all of it in shadow, its lit body, a dome of light on its top. How
     * high and how {@code fresh} it is sets its {@link NukeGrowth#tone tone}.
     */
    void puff(double x, double y, double r, double height, double fresh, double alpha) {
        if (r <= 0.3 || alpha <= 0.01) {
            return;
        }
        Color body = this.growth.tone(height, fresh);
        Color light = BeingPainter.mix(EffectLooks.color(EffectLook.NUKE_FIRE_HOT), EffectLooks.color(EffectLook.NUKE_FIRE_CORE),
                (height - 0.5) / 0.25);
        AffineTransform cloud = this.g.getTransform();
        this.g.translate(x, y);
        this.g.scale(r, r);
        this.fill(SHADED, this.growth.shade(body), alpha);
        this.fill(LIT, body, alpha);
        this.fill(TOP, BeingPainter.mix(body, light, 0.6 - 0.25 * this.growth.cool()), alpha);
        this.g.setTransform(cloud);
    }

    private void fill(Shape shape, Color color, double alpha) {
        this.g.setColor(ColorAlpha.faded(color, alpha));
        this.g.fill(shape);
    }

    /** What {@link #WAY} says in {@code column} at {@code share} of it, on a smooth curve through its rows. */
    private static double along(double share, int column) {
        double at = share * (WAY.length - 1);
        int from = Math.min((int) at, WAY.length - 2);
        double t = at - from;
        double before = WAY[Math.max(0, from - 1)][column];
        double a = WAY[from][column];
        double b = WAY[from + 1][column];
        double after = WAY[Math.min(WAY.length - 1, from + 2)][column];
        return a + 0.5 * t * (b - before + t * (2 * before - 5 * a + 4 * b - after + t * (3 * (a - b) + after - before)));
    }

    /** What of {@code shape} lies within {@code light}, or without it. */
    private static Area cut(Area shape, Ellipse2D light, boolean within) {
        Area left = new Area(shape);
        if (within) {
            left.intersect(new Area(light));
        } else {
            left.subtract(new Area(light));
        }
        return left;
    }
}
