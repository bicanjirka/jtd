package td.ui.tower;

import td.ui.render.BulletDraw;
import td.ui.render.BulletRound;
import td.ui.render.LaserDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/**
 * The Sniper's shots, painted live in board pixels: its bullets and ricochets by round and the hunting scope's laser.
 * Each is a pure function of its draw's progress or clock and a seed.
 */
final class SniperShotArt {

    /** A bullet's streak is this share of its way, drawn as this many pieces. */
    private static final double STREAK_SHARE = 0.45;
    private static final int STREAK_PIECES = 6;
    /** A round wider than this, in cells, carries a white core down its front half. */
    private static final double CORED_CELLS = 0.04;
    private static final int GLITTER = 5;

    private static final double LASER_CELLS = 0.010;
    private static final double LASER_ALPHA = 0.75;
    private static final double LASER_SHIMMER_HZ = 7;
    private static final Color LASER = new Color(255, 60, 60);
    private static final Color LASER_DOT = new Color(0xffd0c8);

    private SniperShotArt() {
    }

    /** How a round is drawn: its tail and head colours, its streak's width and its glow's, in cells, and the glow. */
    private enum Look {
        PLAIN(new Color(0x7ccf6a), Color.WHITE, 0.028, 0, 0, Color.WHITE),
        CRIT(Color.WHITE, Color.WHITE, 0.032, 0.07, 0.30, Color.WHITE),
        FOURTH_SHOT(new Color(0xff4a4a), Color.WHITE, 0.052, 0.20, 0.55, new Color(0xff5a5a)),
        HOLLOW_POINT(new Color(0xc0581e), new Color(0xffc27a), 0.052, 0.15, 0.45, new Color(0xff8a3a)),
        SILVER_ROUND(new Color(0x8fb8ff), new Color(0xf4f8ff), 0.052, 0.16, 0.50, new Color(0xb8d4ff));

        private final Color tail;
        private final Color head;
        private final double width;
        private final double glow;
        private final double glowAlpha;
        private final Color halo;

        Look(Color tail, Color head, double width, double glow, double glowAlpha, Color halo) {
            this.tail = tail;
            this.head = head;
            this.width = width;
            this.glow = glow;
            this.glowAlpha = glowAlpha;
            this.halo = halo;
        }
    }

    private static Look lookOf(BulletRound round) {
        return switch (round) {
            case PLAIN -> Look.PLAIN;
            case CRIT -> Look.CRIT;
            case FOURTH_SHOT -> Look.FOURTH_SHOT;
            case HOLLOW_POINT -> Look.HOLLOW_POINT;
            case SILVER_ROUND -> Look.SILVER_ROUND;
        };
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
     * The streak from its tail to its head along the bullet's path: its glow, then pieces each wider, brighter and
     * nearer the head colour than the one behind, then a white core on a bold round, then its head's glow. A Silver
     * Round leaves glitter behind.
     */
    static void bullet(Graphics2D g2, BulletDraw bullet) {
        double head = bullet.flown();
        double tail = Math.max(0, head - STREAK_SHARE);
        if (head <= tail) {
            return;
        }
        Look look = lookOf(bullet.round());
        double scale = bullet.cellPixels();
        double alpha = bullet.alpha();
        double[][] p = new double[STREAK_PIECES + 1][];
        for (int i = 0; i <= STREAK_PIECES; i++) {
            p[i] = at(bullet, tail + (head - tail) * i / STREAK_PIECES);
        }
        if (look.glow > 0) {
            for (int i = 0; i < STREAK_PIECES; i++) {
                double share = (i + 1.0) / STREAK_PIECES;
                g2.setStroke(round(look.glow * scale * (0.5 + 0.5 * share)));
                g2.setColor(TowerLifeArt.faded(look.halo, look.glowAlpha * alpha * share * 0.5));
                g2.draw(new Line2D.Double(p[i][0], p[i][1], p[i + 1][0], p[i + 1][1]));
            }
        }
        for (int i = 0; i < STREAK_PIECES; i++) {
            double share = i / (STREAK_PIECES - 1.0);
            g2.setStroke(round(look.width * scale * (0.55 + 0.45 * share)));
            g2.setColor(TowerLifeArt.faded(mixed(look.tail, look.head, share * share), alpha * (0.3 + 0.7 * share)));
            g2.draw(new Line2D.Double(p[i][0], p[i][1], p[i + 1][0], p[i + 1][1]));
        }
        if (look.width > CORED_CELLS) {
            g2.setStroke(round(look.width * scale * 0.38));
            g2.setColor(TowerLifeArt.faded(look.head, alpha * 0.9));
            g2.draw(new Line2D.Double(p[STREAK_PIECES / 2][0], p[STREAK_PIECES / 2][1], p[STREAK_PIECES][0],
                    p[STREAK_PIECES][1]));
        }
        double[] tip = p[STREAK_PIECES];
        if (look.glow > 0) {
            TowerLifeArt.glow(g2, tip[0], tip[1], look.glow * scale * 0.9, look.halo, look.glowAlpha * alpha);
            TowerLifeArt.glow(g2, tip[0], tip[1], look.width * scale * 1.4, Color.WHITE, 0.9 * alpha);
        }
        if (look == Look.SILVER_ROUND) {
            double seconds = bullet.seconds();
            for (int i = 0; i < GLITTER; i++) {
                double t = tail + (head - tail) * ((i + 0.5 + 0.3 * Math.sin(seconds * 9 + i * 2.3)) / (GLITTER + 0.5));
                double[] spot = at(bullet, Math.clamp(t, 0, 1));
                double off = (TowerLifeArt.hash(i, (long) (seconds * 12)) - 0.5) * look.glow * scale;
                double size = scale * 0.012 * (0.6 + 0.8 * TowerLifeArt.hash(i + 9, (long) (seconds * 12)));
                g2.setColor(TowerLifeArt.faded(Color.WHITE, 0.85 * alpha));
                g2.fill(new Ellipse2D.Double(spot[0] + off - size, spot[1] - off - size, size * 2, size * 2));
            }
        }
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

    /** A very thin red line from the lens to the enemy, a faint glow along it that shimmers, and a dot where it lands. */
    static void laser(Graphics2D g2, LaserDraw laser) {
        double scale = laser.cellPixels();
        double shimmer = 0.85 + 0.15 * Math.sin(2 * Math.PI * LASER_SHIMMER_HZ * laser.seconds());
        Line2D.Double line = new Line2D.Double(laser.fromX(), laser.fromY(), laser.toX(), laser.toY());
        g2.setStroke(round(LASER_CELLS * scale * 4));
        g2.setColor(TowerLifeArt.faded(LASER, 0.14 * shimmer));
        g2.draw(line);
        g2.setStroke(round(Math.max(0.6, LASER_CELLS * scale)));
        g2.setColor(TowerLifeArt.faded(LASER, LASER_ALPHA * shimmer));
        g2.draw(line);
        TowerLifeArt.glow(g2, laser.toX(), laser.toY(), scale * 0.09, LASER, 0.7 * shimmer);
        double dot = scale * 0.018;
        g2.setColor(TowerLifeArt.faded(LASER_DOT, 0.95));
        g2.fill(new Ellipse2D.Double(laser.toX() - dot, laser.toY() - dot, dot * 2, dot * 2));
    }
}
