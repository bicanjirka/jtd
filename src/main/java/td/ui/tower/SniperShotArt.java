package td.ui.tower;

import td.ui.render.BulletDraw;
import td.ui.render.BulletRound;
import td.ui.render.LaserDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * The Sniper's shots, painted live in board pixels: its bullets and ricochets by round, each a lit sliver with a soft
 * wake, and the hunting scope's laser. Each is a pure function of its draw's progress or clock.
 */
final class SniperShotArt {

    /** A round's wake, in cells: how long and how wide at the head; a heavy round's longer, wider and its body larger. */
    private static final double WAKE_CELLS = 0.85;
    private static final double WAKE_WIDTH_CELLS = 0.035;
    private static final double HEAVY_WAKE_CELLS = 1.1;
    private static final double HEAVY_WAKE_WIDTH_CELLS = 0.06;
    private static final double HEAVY_SIZE = 1.6;
    /** The wake is drawn through this many points, so a ricochet's bends with its hop. */
    private static final int WAKE_POINTS = 5;
    /** The wake's band and its brighter thread down the middle: how faint, how narrow and where the thread starts. */
    private static final double WAKE_ALPHA = 0.26;
    private static final double THREAD_ALPHA = 0.5;
    private static final double THREAD_WIDTH = 0.35;
    private static final double THREAD_FROM = 0.35;
    /** The sliver, in cells: how far back its back reaches and its half-width there, its nose's, and its tip's lamp. */
    private static final double SLIVER_BACK = 0.09;
    private static final double SLIVER_BACK_WIDTH = 0.022;
    private static final double SLIVER_NOSE = 0.05;
    private static final double SLIVER_NOSE_WIDTH = 0.012;
    private static final double TIP_CELLS = 0.016;
    private static final double HALO_CELLS = 0.09;
    private static final double BRIGHT_HALO_CELLS = 0.16;
    private static final double HALO_ALPHA = 0.6;
    /** The glints a Silver Round leaves in its wake: how many, how far apart and how large, in cells. */
    private static final int GLINTS = 3;
    private static final double GLINT_SPACING_CELLS = 0.18;
    private static final double GLINT_CELLS = 0.05;
    /** A round's small shadow on the ground, in cells under it, and how wide. */
    private static final double SHADOW_DROP_CELLS = 0.25;
    private static final double SHADOW_CELLS = 0.03;
    private static final Color SHADOW = new Color(0, 0, 0, 70);

    private static final double LASER_CELLS = 0.010;
    private static final double LASER_ALPHA = 0.75;
    private static final double LASER_SHIMMER_HZ = 7;
    private static final Color LASER = new Color(255, 60, 60);
    private static final Color PURSUIT_LINE = new Color(255, 176, 48);
    private static final Color LONG_SHOT_LINE = new Color(170, 215, 255);
    private static final Color LASER_DOT = new Color(0xffd0c8);

    private SniperShotArt() {
    }

    /** How a round is drawn: its wake's colour, its tip's, its metal, and whether it is heavy or bright. */
    private enum Look {
        PLAIN(new Color(0xe8d8a8), new Color(0xfff4d8), new Color(0xc8a050), false, false),
        CRIT(Color.WHITE, Color.WHITE, new Color(0xc8a050), false, true),
        FOURTH_SHOT(new Color(0xff5a4a), Color.WHITE, new Color(0xc8a050), true, true),
        HOLLOW_POINT(new Color(0xff8a3a), new Color(0xffc890), new Color(0xc8a050), false, false),
        SILVER_ROUND(new Color(0xc8d0dc), new Color(0xf4f8ff), new Color(0xc8d0dc), false, false),
        SNAP_SHOT(new Color(0x5ae0ff), new Color(0xe8fcff), new Color(0xc8a050), false, true),
        LONG_SHOT(new Color(0x9ccaff), Color.WHITE, new Color(0xc8d0dc), true, true);

        private final Color wake;
        private final Color tip;
        private final Color metal;
        private final boolean heavy;
        private final boolean bright;

        Look(Color wake, Color tip, Color metal, boolean heavy, boolean bright) {
            this.wake = wake;
            this.tip = tip;
            this.metal = metal;
            this.heavy = heavy;
            this.bright = bright;
        }
    }

    private static Look lookOf(BulletRound round) {
        return switch (round) {
            case PLAIN -> Look.PLAIN;
            case CRIT -> Look.CRIT;
            case FOURTH_SHOT -> Look.FOURTH_SHOT;
            case HOLLOW_POINT -> Look.HOLLOW_POINT;
            case SILVER_ROUND -> Look.SILVER_ROUND;
            case SNAP_SHOT -> Look.SNAP_SHOT;
            case LONG_SHOT -> Look.LONG_SHOT;
        };
    }

    /** The colour {@code round} is known by. */
    static Color colorOf(BulletRound round) {
        return lookOf(round).wake;
    }

    private static Color mixed(Color a, Color b, double share) {
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * share),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * share),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * share));
    }

    private static BasicStroke round(double width) {
        return new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    /**
     * A round in flight: a short lit sliver of its metal with a lamp at its tip and a halo round it, trailing a soft wake
     * in its colour, a tapered band with a brighter thread down its middle. A Silver Round leaves glints in its wake.
     */
    static void bullet(Graphics2D g2, BulletDraw bullet) {
        double head = bullet.flown();
        if (head <= 0) {
            return;
        }
        Look look = lookOf(bullet.round());
        double scale = bullet.cellPixels();
        double alpha = bullet.alpha();
        double size = look.heavy ? HEAVY_SIZE : 1;
        double[] tip = at(bullet, head);
        double[] heading = heading(bullet, head);
        double ux = heading[0];
        double uy = heading[1];
        double way = Math.max(1, Math.hypot(bullet.toX() - bullet.fromX(), bullet.toY() - bullet.fromY()));
        double tail = Math.max(0, head - (look.heavy ? HEAVY_WAKE_CELLS : WAKE_CELLS) * scale / way);
        double width = (look.heavy ? HEAVY_WAKE_WIDTH_CELLS : WAKE_WIDTH_CELLS) * scale;
        double shadow = SHADOW_CELLS * scale * size;
        g2.setColor(TowerLifeArt.faded(SHADOW, alpha * SHADOW.getAlpha() / 255.0));
        g2.fill(new Ellipse2D.Double(tip[0] - shadow, tip[1] + SHADOW_DROP_CELLS * scale - shadow * 0.45, shadow * 2,
                shadow * 0.9));
        g2.setColor(TowerLifeArt.faded(look.wake, WAKE_ALPHA * alpha));
        g2.fill(wake(bullet, tail, head, width));
        g2.setColor(TowerLifeArt.faded(mixed(look.wake, Color.WHITE, 0.4), THREAD_ALPHA * alpha));
        g2.fill(wake(bullet, tail + (head - tail) * THREAD_FROM, head, width * THREAD_WIDTH));
        if (look == Look.SILVER_ROUND) {
            for (int i = 1; i <= GLINTS; i++) {
                double back = GLINT_SPACING_CELLS * i * scale;
                double side = (i % 2 == 0 ? 1 : -1) * width;
                TowerLifeArt.glow(g2, tip[0] - ux * back - uy * side, tip[1] - uy * back + ux * side,
                        GLINT_CELLS * scale, Color.WHITE, 0.7 * alpha);
            }
        }
        TowerLifeArt.glow(g2, tip[0], tip[1], (look.bright ? BRIGHT_HALO_CELLS : HALO_CELLS) * size * scale, look.wake,
                HALO_ALPHA * alpha);
        double back = SLIVER_BACK * size * scale;
        double nose = SLIVER_NOSE * size * scale;
        double backWidth = SLIVER_BACK_WIDTH * size * scale;
        double noseWidth = SLIVER_NOSE_WIDTH * size * scale;
        g2.setColor(TowerLifeArt.faded(mixed(look.metal, Color.BLACK, 0.25), alpha));
        g2.fill(sliver(tip, ux, uy, back, nose, backWidth, noseWidth, -1));
        double lit = uy >= 0 ? 1 : -1;
        g2.setColor(TowerLifeArt.faded(mixed(look.metal, Color.WHITE, 0.3), alpha));
        g2.fill(sliver(tip, ux, uy, back, nose, backWidth * lit, noseWidth * lit, 0));
        double lamp = TIP_CELLS * size * scale;
        g2.setColor(TowerLifeArt.faded(look.tip, alpha));
        g2.fill(new Ellipse2D.Double(tip[0] + ux * nose - lamp, tip[1] + uy * nose - lamp, lamp * 2, lamp * 2));
    }

    /** The unit heading of the path at {@code t} of the way. */
    private static double[] heading(BulletDraw bullet, double t) {
        double[] here = at(bullet, t);
        double[] before = at(bullet, Math.max(0, t - 0.02));
        double dx = here[0] - before[0];
        double dy = here[1] - before[1];
        double length = Math.hypot(dx, dy);
        if (length < 1e-6) {
            dx = bullet.toX() - bullet.fromX();
            dy = bullet.toY() - bullet.fromY();
            length = Math.max(1e-6, Math.hypot(dx, dy));
        }
        return new double[] {dx / length, dy / length};
    }

    /**
     * The sliver round {@code tip} heading {@code ux, uy}: from {@code back} behind it to {@code nose} ahead, its sides
     * {@code backWidth} and {@code noseWidth} to the left; its right side mirrors them, or, with {@code right} 0, runs
     * down its middle, which leaves its lit half.
     */
    private static Path2D.Double sliver(double[] tip, double ux, double uy, double back, double nose, double backWidth,
                                        double noseWidth, double right) {
        Path2D.Double sliver = new Path2D.Double();
        sliver.moveTo(tip[0] - ux * back + uy * backWidth, tip[1] - uy * back - ux * backWidth);
        sliver.lineTo(tip[0] + ux * nose + uy * noseWidth, tip[1] + uy * nose - ux * noseWidth);
        sliver.lineTo(tip[0] + ux * nose - uy * noseWidth * -right, tip[1] + uy * nose + ux * noseWidth * -right);
        sliver.lineTo(tip[0] - ux * back - uy * backWidth * -right, tip[1] - uy * back + ux * backWidth * -right);
        sliver.closePath();
        return sliver;
    }

    /**
     * The wake from {@code tail} to {@code head} of the way: a band along the path, a point at its tail and
     * {@code width} to each side at its head.
     */
    private static Path2D.Double wake(BulletDraw bullet, double tail, double head, double width) {
        double[][] p = new double[WAKE_POINTS][];
        for (int i = 0; i < WAKE_POINTS; i++) {
            p[i] = at(bullet, tail + (head - tail) * i / (WAKE_POINTS - 1));
        }
        Path2D.Double band = new Path2D.Double();
        band.moveTo(p[0][0], p[0][1]);
        for (int side = 1; side >= -1; side -= 2) {
            for (int k = 1; k < WAKE_POINTS; k++) {
                int i = side > 0 ? k : WAKE_POINTS - k;
                double[] from = p[i - 1];
                double[] to = p[i];
                double d = Math.max(1e-6, Math.hypot(to[0] - from[0], to[1] - from[1]));
                double w = width * i / (WAKE_POINTS - 1.0) * side;
                band.lineTo(p[i][0] - (to[1] - from[1]) / d * w, p[i][1] + (to[0] - from[0]) / d * w);
            }
        }
        band.closePath();
        return band;
    }

    /** The point {@code t} of the way along the bullet's path, bowed as a ricochet's is. */
    private static double[] at(BulletDraw bullet, double t) {
        double fromX = bullet.fromX();
        double fromY = bullet.fromY();
        double toX = bullet.toX();
        double toY = bullet.toY();
        double bowX = (fromX + toX) / 2 - (toY - fromY) * bullet.bow();
        double bowY = (fromY + toY) / 2 + (toX - fromX) * bullet.bow();
        double rest = 1 - t;
        return new double[] {rest * rest * fromX + 2 * rest * t * bowX + t * t * toX,
            rest * rest * fromY + 2 * rest * t * bowY + t * t * toY};
    }

    /**
     * A hairline from the lens to the enemy over a faint halo that shimmers, and a dot where it lands: red where it
     * hunts, amber where it pursues, pale blue where a Long Shot aims.
     */
    static void laser(Graphics2D g2, LaserDraw laser) {
        Color tone = switch (laser.sight()) {
            case HUNT -> LASER;
            case PURSUIT -> PURSUIT_LINE;
            case LONG_SHOT -> LONG_SHOT_LINE;
        };
        double scale = laser.cellPixels();
        double shimmer = 0.85 + 0.15 * Math.sin(2 * Math.PI * LASER_SHIMMER_HZ * laser.seconds());
        Line2D.Double line = new Line2D.Double(laser.fromX(), laser.fromY(), laser.toX(), laser.toY());
        g2.setStroke(round(LASER_CELLS * scale * 4));
        g2.setColor(TowerLifeArt.faded(tone, 0.14 * shimmer));
        g2.draw(line);
        g2.setStroke(round(Math.max(0.6, LASER_CELLS * scale)));
        g2.setColor(TowerLifeArt.faded(mixed(tone, Color.WHITE, 0.3), LASER_ALPHA * shimmer));
        g2.draw(line);
        TowerLifeArt.glow(g2, laser.toX(), laser.toY(), scale * 0.09, tone, 0.7 * shimmer);
        double dot = scale * 0.018;
        g2.setColor(TowerLifeArt.faded(LASER_DOT, 0.95));
        g2.fill(new Ellipse2D.Double(laser.toX() - dot, laser.toY() - dot, dot * 2, dot * 2));
    }
}
