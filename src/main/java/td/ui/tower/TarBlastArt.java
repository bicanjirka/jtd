package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;

import java.awt.Color;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * A shell of tar bursting: a heavy heap of it wells up and slumps back, thick drops fall about it and go under, the heavy ones
 * in a ripple, while the pool runs out to the edge, thick over the core, and settles into the ground it leaves.
 */
final class TarBlastArt {

    private static final double GOLDEN_ANGLE = 2.39996;
    private static final int POINTS = 24;
    private static final int DROPS = 7;
    private static final int BUBBLES = 2;
    /** Every so many drops one is heavy enough to leave a ripple. */
    private static final int A_RIPPLE_IN = 3;
    private static final int SHEENS = 5;
    /** The heap's lumps, the farthest first: across and down from its middle, how high, and how large, in cores. */
    private static final double[][] LUMPS = {{0.22, -0.12, 0.4, 0.5}, {-0.4, 0, 0.26, 0.42}, {0.48, 0.1, 0.18, 0.34}, {-0.06, 0.2, 0.2, 0.46}};

    /** The heap's tones: its shadow, the mass of it, its light. */
    private static final List<EffectLook> HEAP = List.of(EffectLook.TAR_DEEP, EffectLook.TAR_THICK, EffectLook.TAR_LIT);
    private static final Color RIPPLE = BeingPainter.mix(BlastPen.color(EffectLook.TAR_THICK), BlastPen.color(EffectLook.TAR_LIT), 0.4);

    private static final Beat WELLS_UP = new Beat(0, 0.16);
    private static final Beat LUMPS_PART = new Beat(0, 0.14);
    private static final Beat CORE_RUNS = new Beat(0, 0.18);
    private static final Beat POOL_RUNS = new Beat(0, 0.24);
    private static final Beat SLUMPS = new Beat(0.16, 0.46);
    private static final Beat UNDER = new Beat(0.52, 0.64);
    private static final Beat GLOSS_SHOWS = new Beat(0.1, 0.3);
    private static final Beat GLOSS_GOES = new Beat(0.6, 0.8);
    /** How far back along its way the strand of tar behind a drop runs, and where a drop leaves the heap, as shares of its flight. */
    private static final double TAIL = 0.6;
    private static final double OUT_OF_HEAP = 0.15;
    private static final double UNDER_FOR = 0.07;
    private static final double RIPPLE_LASTS = 0.3;
    private static final double BUBBLES_FROM = 0.3;
    private static final double BUBBLE_LASTS = 0.34;
    private static final Beat POOL_GOES = new Beat(0.74, 1);

    private final ShellBlast b;

    private TarBlastArt(ShellBlast b) {
        this.b = b;
    }

    static void ground(ShellBlast blast) {
        blast.lying(POOL_GOES.left(blast.f()), b -> new TarBlastArt(b).lying());
    }

    static void standing(ShellBlast b) {
        TarBlastArt art = new TarBlastArt(b);
        art.drops(true);
        art.heap();
        art.drops(false);
    }

    private void lying() {
        BlastPen pen = this.b.pen();
        double pool = this.b.edge() * (0.18 + 0.82 * POOL_RUNS.thrown(this.b.f()));
        double thick = this.b.core() * (0.2 + 0.8 * CORE_RUNS.thrown(this.b.f()));
        pen.fill(this.pool(pool, 0), EffectLook.TAR_FIELD, 1);
        this.ripples(pool);
        pen.ring(pool, 0.07, BlastPen.color(EffectLook.TAR_LIT), 1);
        this.bubbles();
        pen.g().translate(0.03, 0.05);
        pen.fill(this.pool(thick, 1), EffectLook.TAR_DEEP, 1);
        pen.g().translate(-0.03, -0.05);
        pen.fill(this.pool(thick, 1), EffectLook.TAR_THICK, 1);
        this.sheen(thick);
        this.gloss(pool);
    }

    /** The light on the thick of it, in uneven lumps that slowly run together. */
    private void sheen(double thick) {
        Path2D.Double lit = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < SHEENS; i++) {
            double[] at = BlastShapes.at(i * GOLDEN_ANGLE + this.b.chance(160) * 6, thick * this.b.between(0.2, 0.75, i + 165));
            double wide = thick * this.b.between(0.08, 0.28, i + 170) * (1 - 0.3 * this.b.f());
            lit.append(new Ellipse2D.Double(at[0] - wide, at[1] - wide * 0.3, wide * 2, wide * 0.6), false);
        }
        this.b.pen().fill(lit, EffectLook.TAR_LIT, 1);
    }

    /** A pool out to {@code r}, its edge drawn in here and there by a few hundredths. */
    private Path2D.Double pool(double r, int kind) {
        double[][] edge = new double[POINTS][];
        double turn = this.b.chance(kind + 10) * 6;
        for (int i = 0; i < POINTS; i++) {
            double angle = i * Math.PI * 2 / POINTS;
            double lobes = Math.sin(angle * 3 + turn) + 0.8 * Math.sin(angle * 5 - turn * 2 + this.b.f() * 3);
            edge[i] = BlastShapes.at(angle, r * (1 - 0.014 * (1.8 - lobes)));
        }
        return FlatShapes.smooth(edge);
    }

    /** The light on the pool, sliding to where it lies on the ground the pool leaves. */
    private void gloss(double out) {
        double f = this.b.f();
        FlatPieces.gloss(this.b.pen(), out, FlatPieces.TAR_LIGHT + 0.7 * (1 - f) * (1 - f), 0.75 * GLOSS_SHOWS.gone(f) * GLOSS_GOES.left(f));
    }

    /** Bubbles that swell out of the pool between the core and the edge, and sink back into it. */
    private void bubbles() {
        for (int i = 0; i < BUBBLES; i++) {
            double k = (this.b.f() - BUBBLES_FROM - this.b.between(0, 0.3, i + 130)) / BUBBLE_LASTS;
            if (k > 0 && k < 1) {
                double[] at = BlastShapes.at((i + this.b.chance(i + 140)) * Math.PI * 2 / BUBBLES,
                        this.b.between(this.b.core() * 1.12, this.b.edge() * 0.9, i + 145));
                FlatPieces.bubble(this.b.pen(), at[0], at[1], this.b.between(0.1, 0.2, i + 150) * Math.sin(Math.PI * k));
            }
        }
    }

    /** The dent a heavy drop leaves as it goes under, its near side lit, running out and closing within {@code pool}. */
    private void ripples(double pool) {
        for (int i = 0; i < DROPS; i += A_RIPPLE_IN) {
            double k = (this.b.f() - this.lands(i)) / RIPPLE_LASTS;
            if (k > 0 && k < 1) {
                double far = this.far(i);
                double[] at = BlastShapes.at(this.angle(i), far);
                double r = Math.min(this.large(i) * (0.7 + 1.5 * Easing.out(k)), pool - far);
                double deep = r * 0.42 * Math.sin(Math.PI * Math.sqrt(k));
                this.b.pen().fill(BlastPen.circle(at[0], at[1], r), RIPPLE, 1);
                this.b.pen().fill(BlastPen.circle(at[0] - deep * 0.3, at[1] - deep * 0.3, r - deep * 0.6), EffectLook.TAR_FIELD, 1);
            }
        }
    }

    /**
     * The tar welled up in the middle as one mass, which swells into a few lumps. It slumps and spreads, and as its light and its shadow go
     * it is the pool's again.
     */
    private void heap() {
        double f = this.b.f();
        double up = WELLS_UP.thrown(f);
        double apart = LUMPS_PART.gone(f);
        double core = this.b.core();
        for (int tone = 0; tone < 3; tone++) {
            Path2D.Double mass = new Path2D.Double(Path2D.WIND_NON_ZERO);
            for (int i = 0; i < LUMPS.length; i++) {
                double[] lump = LUMPS[i];
                double down = SLUMPS.gone(f - this.b.between(0, 0.06, i + 20));
                double r = core * lump[3] * this.b.between(0.85, 1.15, i + 25) * (0.4 + 0.6 * up) * (1 - 0.3 * down) * UNDER.left(f);
                double x = this.b.side() * core * lump[0] * apart * (1 + 0.2 * down);
                double y = core * lump[1] * apart - lump[2] * this.b.between(0.8, 1.2, i + 30) * up * (1 - down);
                double shade = 0.13 * r * (1 - down);
                double light = 0.62 * r * (1 - down);
                switch (tone) {
                    case 0 -> mass.append(new Ellipse2D.Double(x - r * 0.97 + shade, y - r * 0.87 + shade * 1.4, r * 1.94, r * 1.74), false);
                    case 1 -> mass.append(new Ellipse2D.Double(x - r, y - r * 0.9, r * 2, r * 1.8), false);
                    default -> mass.append(new Ellipse2D.Double(x - r * 0.2 - light, y - r * 0.45 - light * 0.6, light * 2, light * 1.2), false);
                }
            }
            this.b.pen().fill(mass, HEAP.get(tone), 1);
        }
    }

    /** Thick drops thrown up round the heap, those behind it or those before it, each sinking where it falls. */
    private void drops(boolean behind) {
        double f = this.b.f();
        for (int i = 0; i < DROPS; i++) {
            double lands = this.lands(i);
            double angle = this.angle(i);
            if (Math.sin(angle) < 0 != behind || f <= 0) {
                continue;
            }
            double k = Math.min(1, f / lands);
            double high = this.b.between(0.5, 1.1, i + 90);
            double under = Easing.clamp01((f - lands) / UNDER_FOR);
            double[] at = BlastShapes.thrown(angle, this.far(i), high, k);
            double r = this.large(i) * Easing.inOut((k - OUT_OF_HEAP) * 5) * (1 - under);
            double[] tail = BlastShapes.thrown(angle, this.far(i), high, Math.max(Math.min(k, OUT_OF_HEAP), k - TAIL * (1 - k)));
            this.b.pen().fill(BlastShapes.drop(at[0], at[1], tail[0], tail[1], r * 0.85), EffectLook.TAR_THICK, 1);
            FlatPuff.paint(this.b.pen().g(), at[0], at[1], r, BlastPen.color(EffectLook.TAR_DEEP), BlastPen.color(EffectLook.TAR_THICK),
                    BlastPen.color(EffectLook.TAR_LIT), 1);
        }
    }

    private double angle(int i) {
        return (i + this.b.between(-0.4, 0.4, i + 60)) * Math.PI * 2 / DROPS + this.b.chance(59) * 6;
    }

    private double far(int i) {
        return this.b.between(this.b.core() * 1.15, this.b.edge() * 0.86, i + 80);
    }

    private double large(int i) {
        return i % A_RIPPLE_IN == 0 ? this.b.between(0.17, 0.24, i + 100) : this.b.between(0.08, 0.15, i + 100);
    }

    /** When drop {@code i} falls back into the pool: the heavy ones well apart. */
    private double lands(int i) {
        return i % A_RIPPLE_IN == 0 ? 0.3 + 0.045 * i + this.b.between(0, 0.03, i + 70) : this.b.between(0.3, 0.52, i + 70);
    }
}
