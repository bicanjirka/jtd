package td.ui.enemy;

import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Glows;
import td.ui.render.EnemyLook;
import td.ui.render.StormTwinsBossDraw;
import td.ui.render.StormTwinsDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * Paints the storm's bond as signals, flat and in one white: the stepped arc, the star with its notches of the count
 * left, the bolt a kin rises in with its one pulse, and the arc's pieces lying where a survivor fell in time.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class StormTwinsArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.LIGHTNING);
    private static final Color WHITE = new Color(0xF6F8FF);
    private static final Color SPENT = new Color(0x6A7490);
    /** The arc's joints, whatever its length, so it reads as one line drawn in steps. */
    private static final int JOINTS = 12;
    private static final int BOLT_JOINTS = 8;
    /** The notches round the star: each a tenth of the count. */
    private static final int NOTCHES = 10;
    private static final float BEND = 0.32f;
    private static final float BOLT_CELLS = 7f;
    private static final float PULSE_CELLS = 12f;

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

    /** As far along its joints as {@code share} says. */
    private static Path2D.Double grown(double[][] points, float share) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(points[0][0], points[0][1]);
        double reach = share * (points.length - 1);
        for (int i = 1; i < points.length && i - 1 < reach; i++) {
            double part = Math.min(1.0, reach - (i - 1));
            path.lineTo(points[i - 1][0] + (points[i][0] - points[i - 1][0]) * part,
                    points[i - 1][1] + (points[i][1] - points[i - 1][1]) * part);
        }
        return path;
    }

    private static void paintArc(Graphics2D g2, StormTwinsDraw arc) {
        float cell = arc.cell();
        double[][] points = joints(arc.x(), arc.y(), arc.toX(), arc.toY(), cell, arc.seed(), JOINTS);
        Path2D.Double path = grown(points, arc.share());
        g2.setStroke(new BasicStroke(0.34f * cell, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(LOOK.light(false), 0.22 * arc.alpha()));
        g2.draw(path);
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, 0.075f * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER));
        g2.setColor(EnemyEffects.faded(WHITE, 0.95 * arc.alpha()));
        g2.draw(path);
        double[] tip = {path.getCurrentPoint().getX(), path.getCurrentPoint().getY()};
        Glows.paint(g2, tip[0], tip[1], 0.45 * cell, WHITE, 0.8 * arc.alpha());
    }

    /** A small four-pointed star of fused light, a ring of notches round it: lit for what is left of the count. */
    private static void paintStar(Graphics2D g2, StormTwinsDraw star) {
        float cell = star.cell();
        double x = star.x();
        double y = star.y();
        Glows.paint(g2, x, y, 1.3 * cell, LOOK.light(false), 0.55);
        double r = 0.42 * cell;
        double waist = 0.11 * cell;
        Path2D.Double shape = new Path2D.Double();
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i - Math.PI / 2;
            double reach = i % 2 == 0 ? r : waist;
            double px = x + Math.cos(angle) * reach;
            double py = y + Math.sin(angle) * reach;
            if (i == 0) {
                shape.moveTo(px, py);
            } else {
                shape.lineTo(px, py);
            }
        }
        shape.closePath();
        g2.setColor(WHITE);
        g2.fill(shape);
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

    /** The bolt from high above down to where the kin stands, and the one pulse it sends over the board. */
    private static void paintStrike(Graphics2D g2, StormTwinsDraw strike) {
        float cell = strike.cell();
        float gone = strike.share();
        float fade = (1f - gone) * (1f - gone);
        double pulse = (0.5 + PULSE_CELLS * (1 - (1 - gone) * (1 - gone))) * cell;
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, 0.12f * cell)));
        g2.setColor(EnemyEffects.faded(WHITE, 0.35 * (1f - gone)));
        g2.draw(new Ellipse2D.Double(strike.x() - pulse, strike.y() - pulse, pulse * 2, pulse * 2));
        if (gone > 0.5f) {
            return;
        }
        float bolt = 1f - gone * 2f;
        double[][] points = joints(strike.x(), strike.y() - BOLT_CELLS * cell, strike.x(), strike.y(), cell * 1.6f, strike.seed(),
                BOLT_JOINTS);
        Path2D.Double path = grown(points, 1f);
        g2.setStroke(new BasicStroke(0.45f * cell, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(LOOK.light(false), 0.3 * bolt));
        g2.draw(path);
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, 0.13f * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER));
        g2.setColor(EnemyEffects.faded(WHITE, bolt));
        g2.draw(path);
        Glows.paint(g2, strike.x(), strike.y(), 1.6 * cell, WHITE, 0.8 * fade);
    }

    /** Every other step of the arc, dropped a little to the ground and gone dim, lying there. */
    private static void paintBroken(Graphics2D g2, StormTwinsDraw broken) {
        float cell = broken.cell();
        double[][] points = joints(broken.x(), broken.y(), broken.toX(), broken.toY(), cell, broken.seed(), JOINTS);
        double drop = 0.35 * cell * broken.share();
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, 0.07f * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(WHITE, 0.85 - 0.55 * broken.share()));
        for (int i = 0; i + 1 < points.length; i += 2) {
            double sag = drop * (0.6 + 0.4 * Math.abs(bentBy(broken.seed(), i + 1)));
            g2.draw(new Line2D.Double(points[i][0], points[i][1] + sag, points[i + 1][0], points[i + 1][1] + sag * 0.7));
        }
    }
}
