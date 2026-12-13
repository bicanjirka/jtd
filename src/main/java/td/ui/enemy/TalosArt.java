package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.render.EnemyLook;
import td.ui.render.TalosBossDraw;
import td.ui.render.TalosDraw;
import td.ui.render.TalosShellDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Paints Talos fallen: kneeling as a bronze statue that cools, the nail out of its ankle, and its cuirass thrown over
 * the maze. Both are cut in flat planes, each toned by how it faces one fixed light, so they turn without the light
 * turning with them.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TalosArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.TALOS);
    /** How high the shell flies at the top of its arc, beside how wide it is. */
    private static final double ARC = 4.5;
    private static final double SPINS = 0.75;
    /** The way to the light on the board, and how squarely a plane facing it shows the middle tone. */
    private static final double LIGHT_X = -0.6;
    private static final double LIGHT_Y = -0.35;
    private static final double LIGHT_Z = 0.75;
    private static final double BODY = 0.65;
    /** How the cuirass lies once landed, turned from square. */
    private static final double LAID = 0.4;
    /** Where the rivets sit along its hem, x and y beside its width. */
    private static final double[] RIVETS = {-0.24, 0.3, -0.13, 0.39, 0, 0.42, 0.13, 0.39, 0.24, 0.3};
    private static final double HAIRLINE = 0.6;

    private TalosArt() {
    }

    static void paintOf(Graphics2D g2, TalosBossDraw draw, int scale) {
        switch (draw) {
            case TalosDraw statue -> paintStatue(g2, statue);
            case TalosShellDraw shell -> paintShell(g2, shell);
        }
    }

    /** The bronze's three tones, warmed towards its last light by {@code heat}, the turn it is drawn at, and -1 when mirrored. */
    private record Bronze(Color shade, Color mid, Color lit, double facing, double mirror, Stroke edge) {

        static Bronze of(double heat, double facing, double mirror) {
            Color hot = LOOK.light(true);
            double warm = 0.35 * heat;
            Color shade = BeingPainter.mix(LOOK.material().dark(), hot, warm);
            Color lit = BeingPainter.mix(LOOK.material().lit(), hot, warm);
            return new Bronze(shade, BeingPainter.mix(shade, lit, 0.42), lit, facing, mirror,
                    new BasicStroke((float) HAIRLINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }

        /** The tone of a plane whose outward normal, before the turn, is ({@code nx, ny, nz}). */
        Color toned(double nx, double ny, double nz) {
            double cos = Math.cos(this.facing);
            double sin = Math.sin(this.facing);
            double wx = (nx * cos - ny * sin) * this.mirror;
            double wy = nx * sin + ny * cos;
            double lit = (wx * LIGHT_X + wy * LIGHT_Y + nz * LIGHT_Z)
                    / (Math.sqrt(nx * nx + ny * ny + nz * nz) * Math.sqrt(LIGHT_X * LIGHT_X + LIGHT_Y * LIGHT_Y + LIGHT_Z * LIGHT_Z));
            return lit > BODY ? BeingPainter.mix(this.mid, this.lit, (lit - BODY) / (1 - BODY))
                    : BeingPainter.mix(this.mid, this.shade, Math.min(1, 1.6 * (BODY - lit)));
        }

        /** Fills the plane through {@code corners} (x, y pairs, in units of {@code s}). */
        void plane(Graphics2D g2, double s, double nx, double ny, double nz, double... corners) {
            Path2D.Double path = new Path2D.Double();
            path.moveTo(corners[0] * s, corners[1] * s);
            for (int i = 2; i < corners.length; i += 2) {
                path.lineTo(corners[i] * s, corners[i + 1] * s);
            }
            path.closePath();
            g2.setColor(toned(nx, ny, nz));
            g2.fill(path);
            // Closes the hairline two planes that meet would leave between them.
            g2.setStroke(this.edge);
            g2.draw(path);
        }

        /** A limb from ({@code x0, y0}) to ({@code x1, y1}), {@code w0} to {@code w1} wide, as two planes either side of its ridge. */
        void limb(Graphics2D g2, double s, double x0, double y0, double w0, double x1, double y1, double w1, double rise) {
            double length = Math.max(1e-6, Math.hypot(x1 - x0, y1 - y0));
            double px = -(y1 - y0) / length;
            double py = (x1 - x0) / length;
            plane(g2, s, -px, -py, rise, x0, y0, x1, y1, x1 - px * w1 / 2, y1 - py * w1 / 2, x0 - px * w0 / 2, y0 - py * w0 / 2);
            plane(g2, s, px, py, rise, x0, y0, x1, y1, x1 + px * w1 / 2, y1 + py * w1 / 2, x0 + px * w0 / 2, y0 + py * w0 / 2);
        }

        /** A six-sided boss round ({@code x, y}), {@code r} wide, split along its length into two planes. */
        void boss(Graphics2D g2, double s, double x, double y, double r, double tipX) {
            double h = r * 0.87;
            plane(g2, s, tipX, -0.7, 0.8, x - r, y, x - r / 2, y - h, x + r / 2, y - h, x + r, y);
            plane(g2, s, tipX, 0.7, 0.8, x - r, y, x - r / 2, y + h, x + r / 2, y + h, x + r, y);
        }
    }

    /**
     * Seen from the side as every being is, round its feet at the origin and facing the way it fell: one knee down with
     * its shin along the ground, the other raised, the trunk bowed over both fists on the ground and the crested head
     * hung low before its shoulders. {@code knelt} carries every joint from standing to there.
     */
    private static void paintStatue(Graphics2D g2, TalosDraw statue) {
        double s = statue.size();
        double k = statue.knelt();
        AffineTransform board = g2.getTransform();
        Stroke stroke = g2.getStroke();
        double mirror = Math.cos(statue.facing()) < 0 ? -1 : 1;
        g2.translate(statue.x(), statue.y());
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.35));
        g2.fill(new Ellipse2D.Double(-s * 0.42, -s * 0.1, s * 0.92, s * 0.22));
        g2.scale(mirror, 1);
        Bronze bronze = Bronze.of(statue.heat(), 0, mirror);
        double hipX = lerp(0, -0.04, k);
        double hipY = lerp(-0.6, -0.4, k);
        double shoulderX = lerp(0.02, 0.15, k);
        double shoulderY = lerp(-1.05, -0.76, k);
        double headX = lerp(0.04, 0.34, k);
        double headY = lerp(-1.22, -0.66, k);
        double elbowX = lerp(0.1, 0.34, k);
        double elbowY = lerp(-0.8, -0.42, k);
        double fistX = lerp(0.08, 0.44, k);
        double fistY = lerp(-0.55, -0.06, k);
        // The far arm, behind all else.
        bronze.limb(g2, s, shoulderX + 0.05, shoulderY + 0.02, 0.1, elbowX + 0.07, elbowY, 0.09, 0.2);
        bronze.limb(g2, s, elbowX + 0.07, elbowY, 0.09, fistX + 0.08, fistY + 0.02, 0.08, 0.2);
        // The knee down: thigh to the knee on the ground, the shin laid behind it.
        double kneeX = lerp(-0.06, 0.04, k);
        double kneeY = lerp(-0.3, -0.05, k);
        double heelX = lerp(-0.08, -0.32, k);
        bronze.limb(g2, s, hipX, hipY, 0.17, kneeX, kneeY, 0.13, 0.5);
        bronze.limb(g2, s, kneeX, kneeY, 0.12, heelX, -0.04, 0.09, 0.5);
        bronze.boss(g2, s, kneeX, kneeY, 0.07, 0.2);
        // The trunk, bowed: its back to the light, its front in shade.
        bronze.limb(g2, s, hipX, hipY, 0.3, shoulderX, shoulderY, 0.42, 0.6);
        // The knee up: thigh forward to it, shin straight down to the foot.
        double upX = lerp(0.06, 0.3, k);
        double upY = lerp(-0.3, -0.32, k);
        bronze.limb(g2, s, hipX + 0.04, hipY, 0.17, upX, upY, 0.13, 0.7);
        bronze.limb(g2, s, upX, upY, 0.12, upX + 0.01, -0.04, 0.1, 0.7);
        bronze.plane(g2, s, 0.3, -1, 0.5, upX - 0.05, -0.06, upX + 0.12, -0.06, upX + 0.14, 0, upX - 0.05, 0);
        bronze.boss(g2, s, upX, upY, 0.075, 0.4);
        // The near arm, to its fist on the ground.
        bronze.limb(g2, s, shoulderX, shoulderY, 0.12, elbowX, elbowY, 0.1, 0.8);
        bronze.limb(g2, s, elbowX, elbowY, 0.1, fistX, fistY, 0.08, 0.8);
        bronze.boss(g2, s, fistX + 0.01, fistY + 0.01, 0.06, 0.6);
        bronze.boss(g2, s, shoulderX - 0.02, shoulderY, 0.11, -0.3);
        bronze.boss(g2, s, headX, headY, 0.11, 0.4);
        // The crest over its helm, dulled with the rest, swept back from the brow.
        g2.setColor(BeingPainter.mix(bronze.shade(), LOOK.dark(), 0.35));
        g2.fill(sliverAt(s, headX + 0.08, headY - 0.1, headX - 0.15, headY - 0.17, 0.07));
        g2.setColor(LOOK.dark());
        g2.fill(sliverAt(s, headX + 0.01, headY + 0.01, headX + 0.11, headY + 0.02, 0.03));
        // The vein from its neck to its ankle: lit while it still holds ichor, a dark seam once drained.
        Path2D.Double vein = new Path2D.Double();
        vein.moveTo(s * (headX - 0.06), s * (headY + 0.06));
        vein.lineTo(s * (hipX + 0.12), s * (hipY - 0.02));
        vein.lineTo(s * (upX - 0.02), s * (upY + 0.02));
        vein.lineTo(s * (upX + 0.03), s * -0.06);
        g2.setStroke(new BasicStroke((float) (s * 0.018), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(BeingPainter.mix(LOOK.dark(), LOOK.light(true), statue.vein()));
        g2.draw(vein);
        if (statue.vein() > 0f) {
            Glows.paint(g2, s * (hipX + 0.1), s * (hipY - 0.1), s * 0.35, LOOK.light(true), 0.5 * statue.vein());
        }
        paintNail(g2, s, upX, statue.nail());
        g2.setStroke(stroke);
        g2.setTransform(board);
    }

    private static double lerp(double from, double to, double share) {
        return from + (to - from) * share;
    }

    /** The nail out of the raised leg's ankle at {@code ankleX}, {@code flown} of its hop to where it lies beside it. */
    private static void paintNail(Graphics2D g2, double s, double ankleX, double flown) {
        double hop = 4 * flown * (1 - flown) * 0.25;
        double x = ankleX + 0.04 + 0.18 * flown;
        double y = -0.06 + 0.1 * flown - hop;
        g2.setColor(LOOK.dark());
        g2.fill(sliverAt(s, x - 0.07, 0.05, x + 0.07, 0.05, 0.03));
        g2.setColor(LOOK.material().lit());
        g2.fill(sliverAt(s, x - 0.07, y + 0.02, x + 0.07, y - 0.01, 0.035));
    }

    /**
     * On a high arc while it flies, its shadow crossing the ground below, tumbling over once so its hollow shows; once
     * landed, lying breast up and tilted where it fell, its edge propped dark against the rubble.
     */
    private static void paintShell(Graphics2D g2, TalosShellDraw shell) {
        double t = shell.flown();
        double x = shell.fromX() + (shell.toX() - shell.fromX()) * t;
        double y = shell.fromY() + (shell.toY() - shell.fromY()) * t;
        double lift = 4 * t * (1 - t);
        double w = shell.size();
        double high = ARC * w * lift;
        g2.setColor(EnemyEffects.faded(Color.BLACK, 0.35 * (1 - 0.5 * lift)));
        double shadow = w * (1 - 0.4 * lift);
        g2.fill(new Ellipse2D.Double(x - shadow / 2, y - shadow * 0.3, shadow, shadow * 0.6));
        AffineTransform board = g2.getTransform();
        Stroke stroke = g2.getStroke();
        double turn = t < 1 ? t * SPINS * EnemyEffects.TAU : LAID;
        double flip = t < 1 ? Math.cos(t * EnemyEffects.TAU) : 1;
        g2.translate(x, y - high - w * 0.15);
        g2.rotate(turn);
        Path2D.Double outline = cuirass(w);
        if (t >= 1) {
            AffineTransform lying = g2.getTransform();
            g2.translate(w * 0.05, w * 0.07);
            g2.setColor(LOOK.dark());
            g2.fill(outline);
            g2.setTransform(lying);
        }
        g2.scale(Math.max(0.15, Math.abs(flip)), 1);
        Bronze bronze = Bronze.of(0, turn, 1);
        if (flip < 0) {
            g2.setColor(bronze.shade());
            g2.fill(outline);
            g2.setColor(BeingPainter.mix(bronze.shade(), LOOK.dark(), 0.6));
            AffineTransform rimmed = g2.getTransform();
            g2.scale(0.8, 0.84);
            g2.fill(outline);
            g2.setTransform(rimmed);
        } else {
            // Breast and belly either side of the ridge down its middle.
            bronze.plane(g2, w, -0.9, -0.5, 0.6, 0, -0.32, -0.14, -0.42, -0.3, -0.46, -0.26, -0.22, -0.34, -0.05, -0.33, 0.04, 0, 0.04);
            bronze.plane(g2, w, 0.9, -0.5, 0.6, 0, -0.32, 0.14, -0.42, 0.3, -0.46, 0.26, -0.22, 0.34, -0.05, 0.33, 0.04, 0, 0.04);
            bronze.plane(g2, w, -0.9, 0.4, 0.6, 0, 0.04, -0.33, 0.04, -0.3, 0.3, -0.18, 0.44, 0, 0.48);
            bronze.plane(g2, w, 0.9, 0.4, 0.6, 0, 0.04, 0.33, 0.04, 0.3, 0.3, 0.18, 0.44, 0, 0.48);
            g2.setColor(bronze.shade());
            for (int i = 0; i < RIVETS.length; i += 2) {
                g2.fill(new Ellipse2D.Double((RIVETS[i] - 0.03) * w, (RIVETS[i + 1] - 0.03) * w, 0.06 * w, 0.06 * w));
            }
        }
        g2.setStroke(stroke);
        g2.setTransform(board);
    }

    /** The cuirass's edge, breast up, {@code w} across: the neck cut at its top, an arm hole either side, a rounded hem. */
    private static Path2D.Double cuirass(double w) {
        double[] edge = {0, -0.32, 0.14, -0.42, 0.3, -0.46, 0.26, -0.22, 0.34, -0.05, 0.3, 0.3, 0.18, 0.44, 0, 0.48, -0.18, 0.44,
            -0.3, 0.3, -0.34, -0.05, -0.26, -0.22, -0.3, -0.46, -0.14, -0.42};
        Path2D.Double path = new Path2D.Double();
        path.moveTo(edge[0] * w, edge[1] * w);
        for (int i = 2; i < edge.length; i += 2) {
            path.lineTo(edge[i] * w, edge[i + 1] * w);
        }
        path.closePath();
        return path;
    }

    /** A sliver from ({@code x0, y0}) to ({@code x1, y1}), {@code wide} in its middle, in units of {@code s}. */
    private static Path2D.Double sliverAt(double s, double x0, double y0, double x1, double y1, double wide) {
        return FlatShapes.sliver(x0 * s, y0 * s, x1 * s, y1 * s, wide * s);
    }
}
