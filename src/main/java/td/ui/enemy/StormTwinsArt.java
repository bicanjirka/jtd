package td.ui.enemy;

import td.ui.paint.BoltShapes;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.render.EnemyLook;
import td.ui.render.StormTwinsBossDraw;
import td.ui.render.StormTwinsDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.function.DoubleUnaryOperator;

/**
 * Paints the storm's bond as signals, flat and in one white: the stepped arc, the star with its notches of the count
 * left, the bolt a kin rises in, and the arc's pieces lying where a survivor fell in time.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class StormTwinsArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.LIGHTNING);
    private static final Color WHITE = new Color(0xF6F8FF);
    /** The twins' own charge, which edges all their lightning. */
    private static final Color CHARGE = new Color(0x7A5CE0);
    private static final Color SPENT = new Color(0x6A7490);
    /** The arc's joints, whatever its length, so it reads as one line drawn in steps. */
    private static final int JOINTS = 12;
    private static final int BOLT_JOINTS = 8;
    /** The notches round the star: each a tenth of the count. */
    private static final int NOTCHES = 10;
    private static final float BEND = 0.32f;
    private static final float BOLT_CELLS = 7f;
    /** Half the arc's breadth at the caller and half the calling bolt's at its broadest, and how far their edge stands out, in cells. */
    private static final double ARC_HALF = 0.13;
    private static final double BOLT_HALF = 0.24;
    private static final double EDGE = 0.045;
    /** The joints the arc and the bolt fork at, how far to a side and how long a branch is. */
    private static final int[] ARC_BRANCHES = {3, 6};
    private static final int[] BOLT_BRANCHES = {2, 5};
    /** A step of the arc shorter than this, in cells, bends less. */
    private static final double SHORT_STEP = 0.36;
    private static final double BRANCH_TURN = 0.75;
    private static final double BRANCH_CELLS = 0.8;
    private static final double TIP_CELLS = 0.26;
    /** How much of the strike its bolt is there for. */
    private static final double BOLT_SHARE = 0.55;
    /** Less of a line than this has no direction to be drawn along. */
    private static final double LEAST = 1e-3;
    /** Half the breadth of a piece of a broken arc at its broadest. */
    private static final double SHARD_HALF = 0.09;

    private StormTwinsArt() {
    }

    static void paintOf(Graphics2D g2, StormTwinsBossDraw draw) {
        switch (draw) {
            case StormTwinsDraw twins -> {
                Stroke stroke = g2.getStroke();
                switch (twins.piece()) {
                    case ARC -> paintArc(g2, twins);
                    case STAR -> paintStar(g2, twins);
                    case STRIKE -> paintStrike(g2, twins);
                    case BROKEN -> paintBroken(g2, twins);
                }
                g2.setStroke(stroke);
            }
        }
    }

    /** The arc's joints from ({@code x, y}) to ({@code toX, toY}), each bent aside by its seed, the ends on the line. */
    private static double[][] joints(float x, float y, float toX, float toY, float cell, int seed, int count) {
        double dx = toX - x;
        double dy = toY - y;
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        double nx = -dy / length;
        double ny = dx / length;
        double[][] points = new double[count + 1][2];
        for (int i = 0; i <= count; i++) {
            double t = (double) i / count;
            double bend = i == 0 || i == count ? 0 : bentBy(seed, i) * BEND * cell;
            points[i][0] = x + dx * t + nx * bend;
            points[i][1] = y + dy * t + ny * bend;
        }
        return points;
    }

    /** From -1 to 1, the same for one seed and joint every frame, alternating sides so the line steps. */
    private static double bentBy(int seed, int joint) {
        int h = seed * 0x9E3779B1 + joint * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 13;
        double size = 0.45 + 0.55 * ((h & 0xFFFF) / 65535.0);
        return joint % 2 == 0 ? size : -size;
    }

    /** What of {@code points} lies between {@code from} and {@code to} of the way through its joints, at least a little. */
    private static double[][] part(double[][] points, double from, double to) {
        int steps = points.length - 1;
        double begins = Math.clamp(from, 0, 1 - LEAST) * steps;
        double ends = Math.clamp(to, begins / steps + LEAST, 1) * steps;
        int first = (int) begins + 1;
        int last = (int) Math.ceil(ends) - 1;
        double[][] left = new double[Math.max(0, last - first + 1) + 2][];
        left[0] = at(points, begins);
        for (int i = first; i <= last; i++) {
            left[i - first + 1] = points[i];
        }
        left[left.length - 1] = at(points, ends);
        return left;
    }

    /** The place {@code joint} joints along {@code points}, between two of them where it is no whole number. */
    private static double[] at(double[][] points, double joint) {
        int from = Math.min((int) joint, points.length - 2);
        double share = joint - from;
        return new double[] {points[from][0] + (points[from + 1][0] - points[from][0]) * share,
            points[from][1] + (points[from + 1][1] - points[from][1]) * share};
    }

    /** The arc cut as one fork of lightning: thickest at the caller, thin at its tip, where a small hard star leads it on. */
    private static void paintArc(Graphics2D g2, StormTwinsDraw arc) {
        float cell = arc.cell();
        double small = shortened(arc);
        double broad = ARC_HALF * (0.4 + 0.6 * small);
        double[][] points = joints(arc.x(), arc.y(), arc.toX(), arc.toY(), (float) (cell * small), arc.seed(), JOINTS);
        double[][] grown = part(points, 0, arc.share());
        Bolt bolt = new Bolt(cell);
        bolt.add(grown, t -> broad * Math.min(1, 0.15 + 8 * t) * (1 - 0.7 * t));
        // Each branch comes out as the tip passes its joint, and stays where it forked off.
        for (int i = 0; i < ARC_BRANCHES.length; i++) {
            double out = Math.min(1, arc.share() * JOINTS - ARC_BRANCHES[i]);
            if (out > 0) {
                bolt.branch(points, ARC_BRANCHES[i], BRANCH_CELLS * small * out, broad * 0.5, arc.seed() + i);
            }
        }
        bolt.paint(g2, arc.alpha());
        double[] tip = grown[grown.length - 1];
        double r = TIP_CELLS * cell;
        fill(g2, CHARGE, arc.alpha(), star(tip[0], tip[1], r * 1.45, r * 0.62));
        fill(g2, WHITE, arc.alpha(), star(tip[0], tip[1], r, r * 0.3));
    }

    private static void fill(Graphics2D g2, Color color, double alpha, Shape shape) {
        g2.setColor(EnemyEffects.faded(color, alpha));
        g2.fill(shape);
    }

    /** A star of four points {@code reach} out from ({@code x, y}), {@code waist} between them. */
    private static Path2D.Double star(double x, double y, double reach, double waist) {
        double[][] corners = new double[8][];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = AuraShapes.round(x, y, Math.PI / 4 * i - Math.PI / 2, i % 2 == 0 ? reach : waist);
        }
        return FlatShapes.polygon(corners);
    }

    /** Lightning of the twins, gathered band by band: white, with a crisp edge of their charge. */
    private static final class Bolt {

        private final float cell;
        private final Path2D.Double edge = AuraShapes.path();
        private final Path2D.Double body = AuraShapes.path();

        Bolt(float cell) {
            this.cell = cell;
        }

        /** A band through {@code joints}, {@code half} cells to each side by how far along it is. */
        void add(double[][] joints, DoubleUnaryOperator half) {
            this.edge.append(BoltShapes.band(joints, t -> (half.applyAsDouble(t) + EDGE) * this.cell), false);
            this.body.append(BoltShapes.band(joints, t -> half.applyAsDouble(t) * this.cell), false);
        }

        /** A short branch off joint {@code from} of {@code points}, on out to the side the bolt bends to there. */
        void branch(double[][] points, int from, double cells, double half, int seed) {
            double angle = Math.atan2(points[from + 1][1] - points[from - 1][1], points[from + 1][0] - points[from - 1][0])
                    + (from % 2 == 0 ? BRANCH_TURN : -BRANCH_TURN);
            this.add(AuraShapes.jagged(points[from], angle, cells * this.cell, seed, 4, 0.12), t -> half * (1 - t));
        }

        void paint(Graphics2D g2, double alpha) {
            fill(g2, CHARGE, alpha, this.edge);
            fill(g2, WHITE, alpha, this.body);
        }
    }

    /** A small four-pointed star of fused light, a ring of notches round it: lit for what is left of the count. */
    private static void paintStar(Graphics2D g2, StormTwinsDraw star) {
        float cell = star.cell();
        double x = star.x();
        double y = star.y();
        Glows.paint(g2, x, y, 1.3 * cell, LOOK.light(false), 0.55);
        double r = 0.42 * cell;
        double waist = 0.11 * cell;
        g2.setColor(WHITE);
        g2.fill(star(x, y, r, waist));
        int left = (int) Math.ceil((1f - star.share()) * NOTCHES - 1e-4);
        double inner = 0.66 * cell;
        double outer = 0.86 * cell;
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, 0.09f * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int k = 0; k < NOTCHES; k++) {
            double angle = 2 * Math.PI * k / NOTCHES - Math.PI / 2;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            g2.setColor(k < left ? WHITE : EnemyEffects.faded(SPENT, 0.55));
            g2.draw(new Line2D.Double(x + cos * inner, y + sin * inner, x + cos * outer, y + sin * outer));
        }
    }

    /** The bolt from high above down to where the kin stands. */
    private static void paintStrike(Graphics2D g2, StormTwinsDraw strike) {
        float cell = strike.cell();
        float gone = strike.share();
        double struck = gone / BOLT_SHARE;
        if (struck >= 1) {
            return;
        }
        double[][] points = joints(strike.x(), strike.y() - BOLT_CELLS * cell, strike.x(), strike.y(), cell * 1.6f, strike.seed(),
                BOLT_JOINTS);
        // It strikes down, stands a moment and runs out into the ground from above, never fading through.
        double down = Easing.out(Math.min(1, struck * 7 + 0.3));
        double left = Easing.inOut(0.3, 1, struck);
        double thin = 1 - 0.55 * struck;
        Bolt bolt = new Bolt(cell);
        bolt.add(part(points, left, down), t -> BOLT_HALF * thin * Math.min(1, 0.1 + 4 * t) * (1 - 0.5 * t) * Math.min(1, 0.1 + 6 * (1 - t)));
        for (int i = 0; i < BOLT_BRANCHES.length; i++) {
            double out = Math.min(1, (down * BOLT_JOINTS - BOLT_BRANCHES[i]) / 2) * Math.clamp((BOLT_BRANCHES[i] - left * BOLT_JOINTS) / 1.5, 0, 1);
            if (out > 0) {
                bolt.branch(points, BOLT_BRANCHES[i], BRANCH_CELLS * 1.7 * out, BOLT_HALF * 0.5 * thin,
                        strike.seed() + i);
            }
        }
        bolt.paint(g2, 1);
    }

    /** Every other step of the arc as a sliver, dropped a little to the ground and gone dim, lying there. */
    private static void paintBroken(Graphics2D g2, StormTwinsDraw broken) {
        float cell = broken.cell();
        double small = shortened(broken);
        double[][] points = joints(broken.x(), broken.y(), broken.toX(), broken.toY(), (float) (cell * small), broken.seed(), JOINTS);
        double drop = 0.35 * cell * broken.share();
        Bolt bolt = new Bolt(cell);
        for (int i = 0; i + 1 < points.length; i += 2) {
            double sag = drop * (0.6 + 0.4 * Math.abs(bentBy(broken.seed(), i + 1)));
            double[] from = {points[i][0], points[i][1] + sag};
            double[] to = {points[i + 1][0], points[i + 1][1] + sag * 0.7};
            bolt.add(new double[][] {from, at(new double[][] {from, to}, 0.3), to}, t -> t == 0.5 ? SHARD_HALF : 0);
        }
        bolt.paint(g2, 0.85 - 0.55 * broken.share());
    }

    /** How much of its full bend an arc has: over a short way less, or its steps would close up into one mass. */
    private static double shortened(StormTwinsDraw arc) {
        return Math.min(1, Math.hypot(arc.toX() - arc.x(), arc.toY() - arc.y()) / (JOINTS * SHORT_STEP * arc.cell()));
    }
}
