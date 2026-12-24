package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.StillPictures;
import td.ui.render.BulletRound;
import td.ui.render.ShockWakeDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * The wake of a shot faster than sound: a cone that opens behind its tip as wide as the shot strikes and stands so along
 * the whole way until it lands. Then it claps, for that is when everyone in it is hurt, and thins from the muzzle on. Its
 * walls never close in, so it shows the true reach as long as it is seen.
 */
final class ShockWakeArt {

    private static final int STEPS = 40;
    private static final Color FIELD = new Color(0x7288f0);
    /** The cone's length from the tip to where it is as wide as it gets, in cells, and how much it bulges. */
    private static final double CONE = 2.2;
    private static final double BULGE = 1.25;
    /** It rounds out of the muzzle over this much of its way, in cells, and its walls come up over this much. */
    private static final double ROOT = 0.7;
    private static final double WALLS_ROOT = 1.6;
    /** How thick a wall is, in cells: along the way, what the cone adds at the tip and what the clap adds. */
    private static final double WALL = 0.02;
    private static final double WALL_AT_TIP = 0.075;
    private static final double WALL_CLAPS = 0.055;
    private static final double FIELD_STRENGTH = 0.1;
    private static final double FIELD_CLAPS = 0.22;
    /** Shares of the time after it landed: the clap, a place's thinning, and when the last place, at the target, starts to thin. */
    private static final double CLAP = 0.32;
    private static final double THINS = 0.45;
    private static final double THINS_LAST = 1 - THINS;
    /** The cone runs on past where the shot landed, this many cells in that time. */
    private static final double RUNS_ON = 24;

    private ShockWakeArt() {
    }

    static void wake(Graphics2D g2, ShockWakeDraw wake) {
        double air = wake.wide() + wake.cellPixels() * WALL_AT_TIP;
        StillPictures.paint(g2, wake, () -> new Rectangle2D.Double(Math.min(wake.fromX(), wake.toX()) - air,
                Math.min(wake.fromY(), wake.toY()) - air, Math.abs(wake.toX() - wake.fromX()) + 2 * air,
                Math.abs(wake.toY() - wake.fromY()) + 2 * air), g -> live(g, wake));
    }

    private static void live(Graphics2D g2, ShockWakeDraw wake) {
        double way = Math.hypot(wake.toX() - wake.fromX(), wake.toY() - wake.fromY()) / wake.cellPixels();
        double front = way * wake.flown();
        if (front < 1e-3) {
            return;
        }
        double clap = wake.struck() ? Math.pow(1 - Easing.clamp01(wake.after() / CLAP), 1.5) : 0;
        double tip = front + wake.after() * RUNS_ON;
        double wide = wake.wide() / wake.cellPixels();
        double[] out = new double[STEPS + 1];
        double[] in = new double[STEPS + 1];
        double[] at = new double[STEPS + 1];
        for (int i = 0; i <= STEPS; i++) {
            // Close steps at both ends, where the walls bend.
            double far = front * (1 - Math.cos(Math.PI * i / STEPS)) / 2;
            double open = Math.pow(1 - Easing.clamp01((tip - far) / CONE), BULGE);
            double thins = Easing.clamp01((wake.after() - THINS_LAST * far / way) / THINS);
            double wall = (WALL + WALL_AT_TIP * open + WALL_CLAPS * clap) * Easing.clamp01(far / WALLS_ROOT) * Math.pow(1 - thins, 0.8);
            at[i] = far;
            out[i] = wide * (1 - open) * rounded(far / ROOT);
            in[i] = Math.max(0, out[i] - wall);
        }
        Color light = SniperShotArt.lightOf(BulletRound.LONG_SHOT);
        Color walls = BeingPainter.mix(SniperShotArt.colorOf(BulletRound.LONG_SHOT), light, clap);
        BlastPen.round(g2, wake.fromX(), wake.fromY(), wake.cellPixels(), pen -> {
            pen.g().rotate(Math.atan2(wake.toY() - wake.fromY(), wake.toX() - wake.fromX()));
            pen.fill(between(at, in, in, -1), FIELD, (FIELD_STRENGTH + FIELD_CLAPS * clap) * (1 - Easing.inOut(wake.after())));
            pen.fill(between(at, out, in, 1), walls, 1);
            pen.fill(between(at, negated(out), in, -1), walls, 1);
        });
    }

    /** A quarter circle's rise from 0 to 1. */
    private static double rounded(double share) {
        double left = 1 - Easing.clamp01(share);
        return Math.sqrt(1 - left * left);
    }

    /** The strip along {@code at} from {@code one} to {@code side} times {@code other}. */
    private static Path2D.Double between(double[] at, double[] one, double[] other, int side) {
        Path2D.Double strip = new Path2D.Double();
        for (int i = 0; i < at.length; i++) {
            FlatShapes.to(strip, at[i], one[i]);
        }
        for (int i = at.length - 1; i >= 0; i--) {
            strip.lineTo(at[i], side * other[i]);
        }
        strip.closePath();
        return strip;
    }

    private static double[] negated(double[] values) {
        double[] negated = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            negated[i] = -values[i];
        }
        return negated;
    }
}
