package td.ui.tower;

import td.ui.paint.BoltShapes;
import td.ui.paint.Easing;
import td.ui.render.CasterBoltDraw;
import td.ui.render.EffectLook;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * An enemy's strike at a tower: a few long strides, each ending in a hook that steps back, where a tower's own lightning
 * runs in fine jags; it thickens toward the tower it strikes and ends there in a thorn.
 */
final class CasterBoltArt {

    /** A stride's length, how far its hook steps to each side and back, in cells. */
    private static final double STRIDE = 0.62;
    private static final int FEWEST_STRIDES = 2;
    private static final int MOST_STRIDES = 6;
    private static final double ASIDE = 0.13;
    private static final double BACK = 0.065;
    /** On a short way they are smaller: at most this share of it to a side. */
    private static final double ASIDE_SHARE = 0.17;
    /** How far a hook may stray along the bolt, in strides, and how much its size varies. */
    private static final double STRAYS = 0.35;
    private static final double UNEVEN = 0.4;
    /** Half its breadth in cells at its broadest, how much of that it leaves the caster with, and its heart's share. */
    private static final double HALF = 0.09;
    private static final double LEAVES_WITH = 0.35;
    private static final double HEART = 0.3;
    /** How far its dark edge stands out past it, in cells. */
    private static final double EDGE = 0.035;
    /** How far along its last stride its thorn is broadest as it closes. */
    private static final double THORN_BROADEST = 0.3;
    /** How much broader it strikes than it holds, until when, and from when it runs out into the tower. */
    private static final double STRUCK_BROADER = 0.4;
    private static final double SETTLED = 0.3;
    private static final double LETS_GO = 0.3;

    private CasterBoltArt() {
    }

    /**
     * It strikes whole and lets go from the caster's end, so that it runs into the tower and leaves what it did there.
     * It never fades through: a see-through band costs twice an opaque one.
     */
    static void paint(Graphics2D g2, CasterBoltDraw bolt) {
        double cell = bolt.scale();
        double dx = (bolt.toX() - bolt.fromX()) / cell;
        double dy = (bolt.toY() - bolt.fromY()) / cell;
        double p = bolt.progress();
        if (p >= 1 || dx == 0 && dy == 0) {
            return;
        }
        double[][] laid = hooks(dx, dy, bolt.seed());
        double goes = Math.max(0, (p - LETS_GO) / (1 - LETS_GO));
        double[][] left = left(laid, goes * goes * (laid.length - 1));
        double breadth = HALF * (1 + STRUCK_BROADER * (1 - Easing.out(Math.min(1, p / SETTLED))));
        BlastPen.round(g2, bolt.fromX(), bolt.fromY(), cell, pen -> {
            pen.fill(band(left, breadth, EDGE), EffectLook.STING_SHADE, 1);
            pen.fill(band(left, breadth, 0), EffectLook.HEX_BOLT, 1);
            pen.fill(band(left, breadth * HEART, 0), EffectLook.STING_LIT, 1);
        });
    }

    /** A band through {@code joints}, each as broad as its share of {@code half}, {@code out} wider all along but at its points. */
    private static Path2D band(double[][] joints, double half, double out) {
        return BoltShapes.band(joints, t -> {
            double share = joints[(int) Math.round(t * (joints.length - 1))][2];
            return half * share + out * Math.min(1, share / LEAVES_WITH);
        });
    }

    /**
     * What is left of {@code laid} once {@code gone} of its strides went: it closes to a point behind too, and its thorn
     * keeps a body to the end, so none of it lingers as a thread.
     */
    private static double[][] left(double[][] laid, double gone) {
        int last = laid.length - 1;
        int first = Math.min((int) gone, last - 1);
        double whole = Math.max(0, 1 - gone);
        double[][] left = new double[last - first + 2][];
        left[0] = between(laid[first], laid[first + 1], gone - first);
        left[0][2] *= whole;
        for (int i = 1; i < last - first; i++) {
            double[] joint = laid[first + i];
            left[i] = new double[] {joint[0], joint[1], joint[2] * Math.min(1, first + i - gone + whole)};
        }
        left[last - first] = between(left[last - first - 1], laid[last], THORN_BROADEST);
        left[last - first][2] = (1 - THORN_BROADEST) * Math.min(1, last - gone);
        left[last - first + 1] = laid[last];
        return left;
    }

    /**
     * The bolt's joints in cells round the caster, each with its share of the breadth: at the end of each stride one to
     * its one side, then back to the other.
     */
    private static double[][] hooks(double dx, double dy, int seed) {
        double length = Math.hypot(dx, dy);
        double ux = dx / length;
        double uy = dy / length;
        int strides = (int) Math.clamp(Math.round(length / STRIDE), FEWEST_STRIDES, MOST_STRIDES);
        double small = Math.min(1, length * ASIDE_SHARE / ASIDE);
        double hand = ParticleArt.hash(seed, 1) < 0.5 ? 1 : -1;
        double[][] laid = new double[2 * strides][];
        laid[0] = new double[] {0, 0, LEAVES_WITH};
        for (int i = 1; i < strides; i++) {
            double at = length / strides * (i + STRAYS * (ParticleArt.hash(seed, i + 10) - 0.5));
            double size = small * (1 + UNEVEN * (ParticleArt.hash(seed, i + 30) - 0.5));
            double aside = hand * ASIDE * size;
            double back = BACK * size;
            laid[2 * i - 1] = new double[] {ux * (at + back) - uy * aside, uy * (at + back) + ux * aside,
                    thickened((double) (2 * i - 1) / laid.length)};
            laid[2 * i] = new double[] {ux * (at - back) + uy * aside, uy * (at - back) - ux * aside,
                    thickened((double) 2 * i / laid.length)};
        }
        laid[2 * strides - 1] = new double[] {dx, dy, 0};
        return laid;
    }

    private static double thickened(double along) {
        return LEAVES_WITH + (1 - LEAVES_WITH) * along;
    }

    private static double[] between(double[] from, double[] to, double share) {
        return new double[] {from[0] + (to[0] - from[0]) * share, from[1] + (to[1] - from[1]) * share,
                from[2] + (to[2] - from[2]) * share};
    }
}
