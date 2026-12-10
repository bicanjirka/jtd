package td.ui.enemy;

import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.render.CalderaDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** Paints the Caldera's fire, in a few flat tones from ember to white. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CalderaArt {

    private static final Color EMBER = new Color(0xB8371C);
    private static final Color FIRE = new Color(0xFF7A26);
    private static final Color GOLD = new Color(0xFFC255);
    private static final Color WHITE_HOT = new Color(0xFFF3CF);
    private static final Color ROCK = new Color(0x3A2E33);
    private static final Color ROCK_LIT = new Color(0x6B5A5E);
    private static final Color SMOKE = new Color(0x8A7774);

    /** The cracks round it: which way each runs, and how far, as a share of the longest. */
    private static final double[] CRACK_ANGLES = {0.2, 0.95, 1.5, 2.3, 3.05, 3.6, 4.5, 5.2, 5.75};
    private static final double[] CRACK_REACH = {1, 0.6, 0.85, 0.65, 1, 0.55, 0.8, 0.62, 0.9};
    /** Where the splits in its crust end from its crater, in cells, and the tones of the core in them. */
    private static final double[][] SPLITS = {{-0.46, 0.2}, {-0.2, 0.52}, {0.24, 0.5}, {0.46, 0.14}, {-0.3, -0.22}, {0.28, -0.24}};
    private static final Color[] CORE_TONES = {EMBER, FIRE, GOLD};
    private static final int RAYS = 9;

    /** What flies out of it: which way along the ground, and how far, as a share of the eruption's reach. */
    private static final double[] BOMB_ANGLES = {0.35, 1.1, 1.75, 2.6, 3.5, 4.3, 5.1, 5.8};
    private static final double[] BOMB_REACH = {0.75, 0.5, 0.66, 0.85, 0.6, 0.55, 0.7, 0.95};
    private static final double BOMB_HEIGHT = 0.62;
    private static final double TAIL_SHARE = 0.16;
    private static final int TAIL_STEPS = 4;
    private static final int PLATES = 7;

    private CalderaArt() {
    }

    static void paint(Graphics2D g2, CalderaDraw draw) {
        switch (draw.piece()) {
            case FISSURES -> paintFissures(g2, draw);
            case SMOKE -> paintSmoke(g2, draw);
            case CORE -> paintCore(g2, draw);
            case RAYS -> paintRays(g2, draw);
            case ERUPTION -> paintEruption(g2, draw);
        }
    }

    /** Jagged wedges of lava running out from its foot, a thin bright one inside each. */
    private static void paintFissures(Graphics2D g2, CalderaDraw draw) {
        double open = draw.share();
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 1.1, EMBER, 0.55 * open * draw.alpha());
        for (int i = 0; i < CRACK_ANGLES.length; i++) {
            double long_ = draw.reach() * CRACK_REACH[i] * (0.35 + 0.65 * open);
            g2.setColor(EnemyEffects.faded(EMBER, 0.9 * open * draw.alpha()));
            g2.fill(crack(draw, CRACK_ANGLES[i], long_, draw.reach() * 0.1));
            g2.setColor(EnemyEffects.faded(GOLD, open * draw.alpha()));
            g2.fill(crack(draw, CRACK_ANGLES[i], long_ * 0.72, draw.reach() * 0.045));
        }
    }

    private static Path2D crack(CalderaDraw draw, double angle, double reach, double width) {
        Path2D.Double path = new Path2D.Double();
        double[][] spine = {{0.15, 0}, {0.45, 0.08}, {0.62, -0.06}, {1, 0.03}};
        for (int i = 0; i < spine.length; i++) {
            to(path, draw, angle, reach * spine[i][0], reach * spine[i][1] + width * (1 - spine[i][0]) / 2);
        }
        for (int i = spine.length - 2; i >= 0; i--) {
            to(path, draw, angle, reach * spine[i][0], reach * spine[i][1] - width * (1 - spine[i][0]) / 2);
        }
        path.closePath();
        return path;
    }

    /** On to the point {@code along} and {@code aside} of {@code angle} from the draw's own, flattened onto the ground. */
    private static void to(Path2D path, CalderaDraw draw, double angle, double along, double aside) {
        to(path, draw.x() + Math.cos(angle) * along - Math.sin(angle) * aside,
                draw.y() + (Math.sin(angle) * along + Math.cos(angle) * aside) * 0.8);
    }

    private static void to(Path2D path, double x, double y) {
        if (path.getCurrentPoint() == null) {
            path.moveTo(x, y);
        } else {
            path.lineTo(x, y);
        }
    }

    /** One long tail of smoke up and back from the crater, its foot lit by the fire while the crust is warm. */
    private static void paintSmoke(Graphics2D g2, CalderaDraw draw) {
        g2.setColor(EnemyEffects.faded(SMOKE, 0.28 * draw.alpha()));
        g2.fill(smoke(draw, 1, 0.09));
        if (draw.share() > 0f) {
            g2.setColor(EnemyEffects.faded(FIRE, 0.5 * draw.alpha()));
            g2.fill(smoke(draw, 0.55, 0.075));
            g2.setColor(EnemyEffects.faded(GOLD, 0.9 * draw.alpha()));
            g2.fill(smoke(draw, 0.28, 0.05));
        }
    }

    /** The first {@code share} of the tail, {@code width} wide at the crater, waving and thinning out to a point. */
    private static Path2D smoke(CalderaDraw draw, double share, double width) {
        double[][] spine = new double[TAIL_STEPS * 2 + 1][];
        for (int k = 0; k < spine.length; k++) {
            double along = share * k / (spine.length - 1);
            double wave = Math.sin(draw.seconds() * 1.6 - along * 5) * 0.12 * along;
            spine[k] = new double[] {draw.x() + (-Math.cos(draw.heading()) * 0.6 * along + wave) * draw.reach(),
                draw.y() - along * 0.8 * draw.reach()};
        }
        return tapered(spine, draw.reach() * width, 0);
    }

    /** The open crater and the splits that run down from it, beating slowly. */
    private static void paintCore(Graphics2D g2, CalderaDraw draw) {
        double beat = 0.5 + 0.5 * Math.sin(draw.seconds() * 3);
        double y = draw.y() + draw.reach() * 0.16;
        Glows.paint(g2, draw.x(), y, draw.reach() * (0.75 + 0.1 * beat), FIRE, (0.35 + 0.2 * beat) * draw.alpha());
        for (int tone = 0; tone < CORE_TONES.length; tone++) {
            double wide = draw.reach() * (0.12 - 0.045 * tone);
            g2.setColor(EnemyEffects.faded(CORE_TONES[tone], draw.alpha()));
            for (double[] split : SPLITS) {
                double dx = split[0] * draw.reach();
                double dy = split[1] * draw.reach();
                g2.fill(tapered(new double[][] {{draw.x() + dx * 0.2, y + dy * 0.2},
                    {draw.x() + dx * 0.6 + dy * 0.12, y + dy * 0.6 - dx * 0.12}, {draw.x() + dx, y + dy}}, wide, 0));
            }
            g2.fill(puddle(draw.x(), y, draw.reach() * (0.3 - 0.06 * tone), 0.3));
        }
    }

    /** Needles of light through its breaking crust, longer and brighter as it gathers, over a light that whitens. */
    private static void paintRays(Graphics2D g2, CalderaDraw draw) {
        double in = draw.share() * draw.share();
        for (int i = 0; i < RAYS; i++) {
            double angle = i * EnemyEffects.TAU / RAYS + draw.seconds() * 0.3 + 0.5 * Math.sin(i * 2.4);
            double reach = draw.reach() * draw.share() * (0.45 + 0.55 * Math.abs(Math.sin(i * 1.9)));
            double[] tip = {draw.x() + Math.cos(angle) * reach, draw.y() + Math.sin(angle) * reach};
            double wide = draw.reach() * (0.03 + 0.025 * Math.abs(Math.cos(i * 1.3)));
            g2.setColor(EnemyEffects.faded(i % 2 == 0 ? GOLD : FIRE, (0.1 + 0.65 * in) * draw.alpha()));
            g2.fill(tapered(new double[][] {{draw.x(), draw.y()}, tip}, wide, 0));
        }
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * (0.15 + 0.4 * in), FIRE, 0.8 * in);
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * (0.08 + 0.2 * in), WHITE_HOT, in);
    }

    /** A column of fire, and lava and plates of crust thrown over the board from its foot. */
    private static void paintEruption(Graphics2D g2, CalderaDraw draw) {
        double t = draw.share();
        double up = Easing.out(t * 6) * (1 - Easing.inOut(0.5, 1, t));
        double fade = 1 - Easing.inOut(0.6, 1, t);
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 0.9, FIRE, 0.55 * fade);
        for (int i = 0; i < BOMB_ANGLES.length; i++) {
            if (Math.sin(BOMB_ANGLES[i]) < 0) {
                bomb(g2, draw, i, t);
            }
        }
        column(g2, draw, up, 1, EnemyEffects.faded(EMBER, 0.85 * fade));
        column(g2, draw, up * 0.9, 0.68, EnemyEffects.faded(FIRE, fade));
        column(g2, draw, up * 0.74, 0.4, EnemyEffects.faded(GOLD, fade));
        column(g2, draw, up * 0.55, 0.2, EnemyEffects.faded(WHITE_HOT, fade));
        for (int i = 0; i < PLATES; i++) {
            plate(g2, draw, i, t, fade);
        }
        for (int i = 0; i < BOMB_ANGLES.length; i++) {
            if (Math.sin(BOMB_ANGLES[i]) >= 0) {
                bomb(g2, draw, i, t);
            }
        }
        double flash = Math.max(0, 1 - t * 5);
        Glows.paint(g2, draw.x(), draw.y(), draw.reach() * 0.7, WHITE_HOT, 0.9 * flash * flash);
    }

    /** One tone of the column: narrow at the crater, spreading into tongues at its top. */
    private static void column(Graphics2D g2, CalderaDraw draw, double up, double wide, Color color) {
        double h = draw.reach() * up;
        double w = draw.reach() * 0.2 * wide;
        if (h < 1) {
            return;
        }
        double sway = Math.sin(draw.seconds() * 5) * w * 0.25;
        double[][] outline = {{-0.55, 0.04}, {-0.5, 0.35}, {-0.95, 0.72}, {-0.7, 0.68}, {-0.62, 0.95}, {-0.28, 0.8}, {0, 1.08},
            {0.3, 0.82}, {0.66, 0.98}, {0.72, 0.7}, {1, 0.76}, {0.5, 0.35}, {0.55, 0.04}};
        Path2D.Double path = new Path2D.Double();
        for (double[] point : outline) {
            to(path, draw.x() + point[0] * w + sway * point[1], draw.y() - point[1] * h);
        }
        path.closePath();
        g2.setColor(color);
        g2.fill(path);
    }

    /** A gout of lava on its way over, a tail of fire behind it, and the puddle it leaves where it lands. */
    private static void bomb(Graphics2D g2, CalderaDraw draw, int i, double t) {
        double flight = t / (0.5 + 0.2 * BOMB_REACH[i]);
        double size = draw.reach() * (0.03 + 0.012 * (i % 3));
        if (flight >= 1) {
            double cooled = Easing.clamp01((flight - 1) * 2.5);
            double[] at = flown(draw, BOMB_ANGLES[i], BOMB_REACH[i], 1);
            g2.setColor(EnemyEffects.faded(EMBER, 1 - cooled));
            g2.fill(puddle(at[0], at[1], size * 2.4, i));
            g2.setColor(EnemyEffects.faded(GOLD, Math.max(0, 1 - cooled * 2)));
            g2.fill(puddle(at[0], at[1], size * 1.3, i));
            return;
        }
        tail(g2, draw, i, flight, size, EMBER, TAIL_SHARE);
        tail(g2, draw, i, flight, size * 0.7, FIRE, TAIL_SHARE * 0.7);
        tail(g2, draw, i, flight, size * 0.45, GOLD, TAIL_SHARE * 0.4);
    }

    /** A tail along the way gout {@code i} has flown, from its head back. */
    private static void tail(Graphics2D g2, CalderaDraw draw, int i, double flight, double size, Color color, double share) {
        double[][] spine = new double[TAIL_STEPS + 1][];
        for (int k = 0; k <= TAIL_STEPS; k++) {
            spine[k] = flown(draw, BOMB_ANGLES[i], BOMB_REACH[i], Math.max(0, flight - share * k / TAIL_STEPS));
        }
        g2.setColor(color);
        g2.fill(tapered(spine, size, size));
    }

    /**
     * A band along {@code spine} that thins from {@code width} to either side at its first point to nothing at its last,
     * its wide end drawn out to a tip {@code lead} before it.
     */
    private static Path2D tapered(double[][] spine, double width, double lead) {
        Path2D.Double path = new Path2D.Double();
        int last = spine.length - 1;
        double[][] far = new double[last][];
        for (int k = 0; k < last; k++) {
            double dx = spine[k][0] - spine[k + 1][0];
            double dy = spine[k][1] - spine[k + 1][1];
            double length = Math.max(0.01, Math.hypot(dx, dy));
            if (k == 0) {
                to(path, spine[0][0] + dx / length * lead, spine[0][1] + dy / length * lead);
            }
            double acrossX = -dy / length * width * (last - k) / last;
            double acrossY = dx / length * width * (last - k) / last;
            to(path, spine[k][0] + acrossX, spine[k][1] + acrossY);
            far[k] = new double[] {spine[k][0] - acrossX, spine[k][1] - acrossY};
        }
        to(path, spine[last][0], spine[last][1]);
        for (int k = last - 1; k >= 0; k--) {
            to(path, far[k][0], far[k][1]);
        }
        path.closePath();
        return path;
    }

    /** Where what was thrown {@code reach} far along {@code angle} is, {@code flight} of the way over. */
    private static double[] flown(CalderaDraw draw, double angle, double reach, double flight) {
        double out = draw.reach() * reach * flight;
        double up = draw.reach() * BOMB_HEIGHT * 4 * flight * (1 - flight);
        return new double[] {draw.x() + Math.cos(angle) * out, draw.y() + Math.sin(angle) * out * 0.8 - up};
    }

    /** A puddle of lava on the ground. */
    private static Path2D puddle(double x, double y, double r, double turn) {
        Path2D.Double path = new Path2D.Double();
        for (int k = 0; k < 7; k++) {
            double angle = turn + k * EnemyEffects.TAU / 7;
            double out = r * (0.8 + 0.25 * Math.sin(k * 2.2 + turn));
            to(path, x + Math.cos(angle) * out, y + Math.sin(angle) * out * 0.6);
        }
        path.closePath();
        return path;
    }

    /** A plate of its crust, spinning as it flies. */
    private static void plate(Graphics2D g2, CalderaDraw draw, int i, double t, double fade) {
        double flight = Math.min(1, t * 1.9);
        double angle = 0.5 + i * EnemyEffects.TAU / PLATES;
        double[] at = flown(draw, angle, 0.34 + 0.08 * (i % 3), flight);
        double r = draw.reach() * (0.055 + 0.012 * (i % 2));
        double turn = angle + flight * (i % 2 == 0 ? 5 : -5);
        double tip = 0.35 + 0.65 * Math.abs(Math.cos(flight * 6 + i));
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        double[][] outline = {{-1, -0.5}, {0.4, -0.75}, {1, 0.1}, {0.2, 0.75}, {-0.8, 0.5}};
        Path2D.Double whole = new Path2D.Double();
        Path2D.Double lit = new Path2D.Double();
        for (int k = 0; k < outline.length; k++) {
            double px = outline[k][0] * r;
            double py = outline[k][1] * r * tip;
            double sx = at[0] + px * cos - py * sin;
            double sy = at[1] + px * sin + py * cos;
            to(whole, sx, sy);
            if (k < 3) {
                to(lit, sx, sy);
            }
        }
        whole.closePath();
        lit.closePath();
        g2.setColor(EnemyEffects.faded(ROCK, fade));
        g2.fill(whole);
        g2.setColor(EnemyEffects.faded(ROCK_LIT, fade));
        g2.fill(lit);
    }
}
