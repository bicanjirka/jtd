package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.render.MoraleDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Paints Morale: broken discs of light round a body with rays between them, rising off the ground round a tower and
 * coming down on an enemy, closing on it as they land. The cast sends several at once; while it lasts one follows
 * another, faint and slow, over a ring at the foot whose marks go out one by one with the time left.
 */
final class MoraleArt {

    /** What a side is drawn in: its discs, the light in them, how thick they are against their reach, and how often one follows. */
    private record Side(Color body, Color light, double thick, double period) {
    }

    private static final Side LIFTED = new Side(new Color(0xffb84a), new Color(0xfff0c8), 0.17, 1.8);
    private static final Side BROKEN = new Side(new Color(0xc22a4e), new Color(0xff8a94), 0.26, 1.0);
    /** How flat a disc lies: its height against its width. */
    private static final double FLAT = 0.42;
    private static final double TURN = 2 * Math.PI;
    /** The marks a disc is broken into, and the share of its place each fills. */
    private static final int MARKS = 12;
    private static final double FILLED = 0.68;
    private static final double HAIRLINE = 0.035;
    /** The cast's discs, how long after one another they set out and how long each travels, in seconds. */
    private static final int CAST_DISCS = 3;
    private static final double CAST_APART = 0.17;
    private static final double CAST_TRAVEL = 0.8;
    /** When the slow discs that follow it begin, and how strong they are beside the cast's. */
    private static final double FOLLOW_FROM = 1.0;
    private static final double FOLLOW_STRENGTH = 0.6;
    /** The rays: how many, how long each is against its way, how wide in cells, and how far past the discs they go. */
    private static final int RAYS = 7;
    private static final double RAY_LONG = 0.95;
    private static final double RAY_WIDE = 0.045;
    private static final double RAY_PAST = 1.3;
    /** How far off its even place a ray stands, so that they never read as a fence. */
    private static final double RAY_ASTRAY = 0.55;
    /** How much wider a disc is as it sets out down on an enemy, and as it goes off the top of a tower. */
    private static final double WIDER = 0.35;
    /** How long the ring at the foot takes to light, and to go out with its last mark, in seconds. */
    private static final double FOOT_LIGHTS = 0.2;
    private static final double FOOT_ENDS = 0.35;
    /** How fast a disc turns, in radians a second. */
    private static final double SPIN = 0.5;

    private MoraleArt() {
    }

    static void paint(Graphics2D g2, MoraleDraw m) {
        Side side = m.lifts() ? LIFTED : BROKEN;
        foot(g2, m, side);
        for (int i = 0; i < CAST_DISCS; i++) {
            travelling(g2, m, side, (m.seconds() - i * CAST_APART) / CAST_TRAVEL, 1, i);
        }
        double following = m.seconds() - FOLLOW_FROM;
        if (following >= 0) {
            int round = (int) (following / side.period());
            // One sets out only if it has the time to arrive.
            if (FOLLOW_FROM + (round + 1) * side.period() <= m.length()) {
                travelling(g2, m, side, following / side.period() - round, FOLLOW_STRENGTH, round);
            }
        }
    }

    /** The ring at the foot, a mark of it for each share of the time left. */
    private static void foot(Graphics2D g2, MoraleDraw m, Side side) {
        double left = Math.clamp(1 - m.seconds() / m.length(), 0, 1);
        double lit = Math.min(Easing.out(Math.min(1, m.seconds() / FOOT_LIGHTS)),
                Math.min(1, (m.length() - m.seconds()) / FOOT_ENDS));
        if (lit <= 0) {
            return;
        }
        fill(g2, side.body(), 0.35 * lit, ring(m, 0, m.radius(), HAIRLINE, 1, 1, 0));
        fill(g2, side.body(), 0.9 * lit, ring(m, 0, m.radius(), side.thick(), FILLED, left, 0));
    }

    /** A disc with its rays, {@code p} of its way along the body; nothing before it sets out or once it is there. */
    private static void travelling(Graphics2D g2, MoraleDraw m, Side side, double p, double strength, int seed) {
        if (p <= 0 || p >= 1) {
            return;
        }
        double up = m.lifts() ? Easing.out(p) : 1 - p * p;
        double wide = m.radius() * (1 + WIDER * (m.lifts() ? p * p * 0.5 : 1 - p));
        double seen = strength * Math.min(1, p / 0.15) * Math.min(1, (1 - p) / 0.35);
        double turned = (m.lifts() ? SPIN : -SPIN) * m.seconds() + seed;
        double lies = up * m.height();
        rays(g2, m, side, p, lies, seen, seed);
        fill(g2, side.body(), 0.8 * seen, ring(m, lies, wide, side.thick(), FILLED, 1, turned));
        fill(g2, side.light(), seen, ring(m, lies, wide * (1 - side.thick()), HAIRLINE, 1, 1, turned));
    }

    /** Rays round the body, each a needle pointed the way it goes. Over an enemy none stands up from its disc, which
     * would read as a crown. */
    private static void rays(Graphics2D g2, MoraleDraw m, Side side, double p, double lies, double seen, int seed) {
        Path2D.Double needles = new Path2D.Double();
        double half = RAY_WIDE * m.cell() / 2;
        double top = m.height() * RAY_PAST;
        for (int i = 0; i < RAYS; i++) {
            // Each a little longer, later and further aside than its neighbour.
            double luck = (i * 3 + seed * 2) % RAYS / (double) RAYS;
            double angle = TURN * (i + 0.37 * seed + RAY_ASTRAY * luck) / RAYS;
            if (Math.sin(angle) > 0 != m.near()) {
                continue;
            }
            double head = Easing.out(Math.min(1, p * (1.3 - 0.5 * luck)));
            double x = m.x() + m.radius() * Math.cos(angle);
            double foot = m.y() + m.radius() * FLAT * Math.sin(angle);
            double headUp = m.lifts() ? top * head : m.height() * (1 - head);
            double reach = RAY_LONG * m.height() * (0.35 + 0.65 * luck);
            double tailUp = m.lifts() ? Math.max(0, headUp - reach) : Math.min(lies, headUp + reach);
            if (m.lifts() ? headUp <= tailUp : headUp >= tailUp) {
                continue;
            }
            double headAt = foot - headUp;
            double tailAt = foot - tailUp;
            double neck = headAt + (tailAt - headAt) * 0.25;
            needles.moveTo(x, headAt);
            needles.lineTo(x + half, neck);
            needles.lineTo(x, tailAt);
            needles.lineTo(x - half, neck);
            needles.closePath();
        }
        fill(g2, side.light(), 0.85 * seen, needles);
    }

    /**
     * This half of a flat ring {@code up} over the foot: its marks each {@code filled} of their place and the ring
     * {@code whole} of the way round, the last mark in part.
     */
    private static Path2D.Double ring(MoraleDraw m, double up, double radius, double thick, double filled, double whole,
                                      double turned) {
        Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        double place = TURN / MARKS;
        double from = m.near() ? 0 : Math.PI;
        double turn = turned % TURN;
        for (int i = 0; i < MARKS; i++) {
            double share = Math.clamp(whole * MARKS - i, 0, 1);
            double start = turn + i * place;
            double end = start + place * filled * share;
            for (int lap = -1; lap <= 1; lap++) {
                double a = Math.max(start + lap * TURN, from);
                double b = Math.min(end + lap * TURN, from + Math.PI);
                if (b > a) {
                    mark(path, m.x(), m.y() - up, radius, radius * (1 - thick), a, b);
                }
            }
        }
        return path;
    }

    private static void mark(Path2D.Double path, double x, double y, double outer, double inner, double a, double b) {
        double middle = (a + b) / 2;
        // A curve's handle, so that it passes through the ring at its middle.
        double bow = 1 / Math.cos((b - a) / 2);
        path.moveTo(x + outer * Math.cos(a), y + outer * FLAT * Math.sin(a));
        path.quadTo(x + outer * bow * Math.cos(middle), y + outer * bow * FLAT * Math.sin(middle),
                x + outer * Math.cos(b), y + outer * FLAT * Math.sin(b));
        path.lineTo(x + inner * Math.cos(b), y + inner * FLAT * Math.sin(b));
        path.quadTo(x + inner * bow * Math.cos(middle), y + inner * bow * FLAT * Math.sin(middle),
                x + inner * Math.cos(a), y + inner * FLAT * Math.sin(a));
        path.closePath();
    }

    private static void fill(Graphics2D g2, Color color, double alpha, Path2D.Double shape) {
        g2.setColor(ColorAlpha.faded(color, alpha));
        g2.fill(shape);
    }
}
