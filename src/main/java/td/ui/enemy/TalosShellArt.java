package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.enemy.TalosArt.Bronze;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.StillPictures;
import td.ui.render.EnemyLook;
import td.ui.render.TalosShellDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints the cuirass Talos throws: a breastplate and a back plate, hollow and dark inside, joined at the flanks and open at
 * the neck, the arms and the hem. It is turned as a body in space, so its hollow comes round as it tumbles, and it comes
 * to rest upright on its hem, leaning.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TalosShellArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.TALOS);
    /** How high it flies at the top of its arc and how high it was worn, beside how wide it is. */
    private static final double ARC = 3.8;
    private static final double WORN = 0.75;
    /** How it lies once landed: turned round its own length, tipped toward the viewer, leaning; in radians. */
    private static final double YAW = 0.5;
    private static final double PITCH = 0.55;
    private static final double LEAN = 0.42;
    /** How much of a turn it leans over in its flight. */
    private static final double ROLLS = 0.6;
    /**
     * The planes of the right half of its breastplate, each by its corners from the upper left on: how far aside, how high and
     * how far forward. The breast folds down the middle; a strap goes over the shoulder between the neck and the arm hole,
     * which is cut deep into the flank; the waist is drawn in and the hem hangs lower in front. The other half and the back
     * plate mirror them.
     */
    private static final Plane[] PLANES = {
        new Plane(Rim.UPPER, new double[][] {{0, 0.22, 0.3}, {0.15, 0.29, 0.23}, {0.25, 0, 0.26}, {0, -0.02, 0.36}}),
        new Plane(Rim.RIGHT, new double[][] {{0.14, 0.5, 0.05}, {0.38, 0.43, 0.04}, {0.31, 0.2, 0.15}, {0.15, 0.29, 0.23}}),
        new Plane(Rim.RIGHT, new double[][] {{0.15, 0.29, 0.23}, {0.31, 0.2, 0.15}, {0.44, -0.04, 0.05}, {0.25, 0, 0.26}}),
        new Plane(Rim.NONE, new double[][] {{0, -0.02, 0.36}, {0.25, 0, 0.26}, {0.18, -0.2, 0.2}, {0, -0.22, 0.25}}),
        new Plane(Rim.NONE, new double[][] {{0.25, 0, 0.26}, {0.44, -0.04, 0.05}, {0.34, -0.18, 0.03}, {0.18, -0.2, 0.2}}),
        new Plane(Rim.LOWER, new double[][] {{0, -0.22, 0.25}, {0.18, -0.2, 0.2}, {0.24, -0.46, 0.27}, {0, -0.52, 0.33}}),
        new Plane(Rim.LOWER, new double[][] {{0.18, -0.2, 0.2}, {0.34, -0.18, 0.03}, {0.43, -0.38, 0.04}, {0.24, -0.46, 0.27}})};
    /** How broad the bright rim of its openings is. */
    private static final double RIM = 0.05;

    private TalosShellArt() {
    }

    static void paint(Graphics2D g2, TalosShellDraw shell) {
        if (shell.flown() < 1f) {
            draw(g2, shell);
            return;
        }
        double w = shell.size();
        StillPictures.paint(g2, shell, () -> new Rectangle2D.Double(shell.toX() - w, shell.toY() - w * 1.2, w * 2, w * 2), g -> draw(g, shell));
    }

    /** On a high arc while it flies, its shadow crossing the ground below. */
    private static void draw(Graphics2D g2, TalosShellDraw shell) {
        double t = shell.flown();
        double w = shell.size();
        double lift = 4 * t * (1 - t);
        double x = shell.fromX() + (shell.toX() - shell.fromX()) * t;
        double y = shell.fromY() + (shell.toY() - shell.fromY()) * t;
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.4 * (1 - 0.5 * lift)));
        double shadow = w * (1 - 0.4 * lift);
        // It creeps under the hem as the shell comes down on it, leaning.
        g2.fill(new Ellipse2D.Double(x - shadow * (0.55 + 0.12 * t), y - shadow * 0.18, shadow * 1.15, shadow * (0.5 - 0.08 * t)));
        AffineTransform board = g2.getTransform();
        Stroke stroke = g2.getStroke();
        g2.translate(x, y - w * (ARC * lift + WORN * (1 - t) + 0.22 * t));
        double left = 1 - t;
        Turn turn = Turn.of(YAW + left * 2, PITCH + left * EnemyEffects.TAU, LEAN - left * ROLLS * EnemyEffects.TAU);
        Bronze bronze = Bronze.of(shell.heat(), 0, 1);
        // Hollow like a pipe: whatever shows its inner side lies behind whatever shows its outer.
        plates(g2, w, turn, bronze, false);
        plates(g2, w, turn, bronze, true);
        g2.setStroke(stroke);
        g2.setTransform(board);
    }

    /** Its plates that show their outer side, or those that show their hollow. */
    private static void plates(Graphics2D g2, double w, Turn turn, Bronze bronze, boolean outer) {
        for (Plane plane : PLANES) {
            for (int side = -1; side <= 1; side += 2) {
                for (int front = -1; front <= 1; front += 2) {
                    plate(g2, w, turn, bronze, outer, plane, side, front);
                }
            }
        }
    }

    private static void plate(Graphics2D g2, double w, Turn turn, Bronze bronze, boolean outer, Plane plane, int side, int front) {
        double[] a = turn.at(plane.corners()[0], side, front);
        double[] b = turn.at(plane.corners()[1], side, front);
        double[] c = turn.at(plane.corners()[2], side, front);
        double[] d = turn.at(plane.corners()[3], side, front);
        double[] out = normal(a, b, d, side * front);
        if (out[2] > 0 != outer) {
            return;
        }
        if (outer) {
            bronze.plane(g2, w, out[0], out[1], out[2], a[0], a[1], b[0], b[1], c[0], c[1], d[0], d[1]);
        } else {
            g2.setColor(BeingPainter.mix(bronze.shade(), LOOK.dark(), front > 0 ? 0.45 : 0.75));
            g2.fill(quad(w, a, b, c, d));
        }
        // The rim that catches the light, round each of its openings.
        g2.setColor(outer ? bronze.lit() : bronze.mid());
        switch (plane.rim()) {
            case UPPER -> g2.fill(rim(w, a, b, c, d));
            case RIGHT -> g2.fill(rim(w, b, c, d, a));
            case LOWER -> g2.fill(rim(w, c, d, a, b));
            case NONE -> {
            }
        }
    }

    /** A strip along the edge from {@code a} to {@code b} of the plane through all four. */
    private static Path2D.Double rim(double w, double[] a, double[] b, double[] c, double[] d) {
        return quad(w, a, b, between(b, c, RIM / Math.hypot(c[0] - b[0], c[1] - b[1])), between(a, d, RIM / Math.hypot(d[0] - a[0], d[1] - a[1])));
    }

    private static double[] between(double[] from, double[] to, double share) {
        double held = Math.min(1, share);
        return new double[] {from[0] + (to[0] - from[0]) * held, from[1] + (to[1] - from[1]) * held};
    }

    private static Path2D.Double quad(double w, double[]... corners) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(corners[0][0] * w, corners[0][1] * w);
        for (int i = 1; i < corners.length; i++) {
            path.lineTo(corners[i][0] * w, corners[i][1] * w);
        }
        path.closePath();
        return path;
    }

    /** The way the plane through three of its corners faces; {@code hand} is -1 for one laid out the other way round. */
    private static double[] normal(double[] a, double[] b, double[] d, int hand) {
        double ux = b[0] - a[0];
        double uy = b[1] - a[1];
        double uz = b[2] - a[2];
        double vx = d[0] - a[0];
        double vy = d[1] - a[1];
        double vz = d[2] - a[2];
        return new double[] {hand * (uy * vz - uz * vy), hand * (uz * vx - ux * vz), hand * (ux * vy - uy * vx)};
    }

    /** Which edge of a plane is one of an opening. */
    private enum Rim { NONE, UPPER, RIGHT, LOWER }

    /** One plane of a plate and which of its edges shines. */
    private record Plane(Rim rim, double[][] corners) {
    }

    /** How it is turned: across the screen, down it and toward the viewer, in units of its width. */
    private record Turn(double cosYaw, double sinYaw, double cosPitch, double sinPitch, double cosLean, double sinLean) {

        static Turn of(double yaw, double pitch, double lean) {
            return new Turn(Math.cos(yaw), Math.sin(yaw), Math.cos(pitch), Math.sin(pitch), Math.cos(lean), Math.sin(lean));
        }

        /** Where a corner of a plane lies, on that {@code side} of it and that plate. */
        double[] at(double[] corner, int side, int front) {
            return this.at(side * corner[0], corner[1], front * corner[2]);
        }

        private double[] at(double x, double up, double fore) {
            double across = x * this.cosYaw + fore * this.sinYaw;
            double deep = fore * this.cosYaw - x * this.sinYaw;
            double high = up * this.cosPitch - deep * this.sinPitch;
            double near = up * this.sinPitch + deep * this.cosPitch;
            return new double[] {across * this.cosLean + high * this.sinLean, across * this.sinLean - high * this.cosLean, near};
        }
    }
}
