package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.SpellLooks;
import td.ui.paint.Tones;
import td.ui.render.SpellLook;
import td.ui.render.TetherCordDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * Paints the Tether: a cord out of the tear, lying on the ground, to a loop round the foot of what it holds, so what it
 * holds stands in the loop. It runs out light first and draws the loop tight; on an enemy it lies taut and still; on a
 * tower the light runs along it into the tower, and the loop unwinds as its time runs out. As it lets go the loop opens
 * and the cord is drawn back into the tear.
 */
final class TetherArt {

    private static final Color CORD = SpellLooks.color(SpellLook.TETHER);
    private static final Tones TONES = Tones.of(CORD);
    private static final Color LIGHT = Tones.toward(CORD, Color.WHITE, 0.6f);
    private static final Color SLIT_DARK = Tones.toward(CORD, Color.BLACK, 0.85f);
    /** In cells: the cord's halo, body and light, and the loop's band. */
    private static final double HALO = 0.16;
    private static final double BODY = 0.05;
    private static final double LINE = 0.018;
    private static final double BAND = 0.08;
    /** In cells: the little tear the cord comes out of. */
    private static final double SLIT = 0.14;
    /** How many times quicker than the cord runs out the tear it comes out of opens. */
    private static final double SLIT_OPENS = 3;
    private static final float HALO_ALPHA = 0.22f;
    /** How flat the loop lies: its height against its width. */
    private static final double FLAT = 0.42;
    /** How much wider the loop is as it is thrown, and as it lets go. */
    private static final double THROWN_WIDE = 0.7;
    private static final double LET_GO_WIDE = 0.6;
    /**
     * The shares of the cast: the cord lashes out to its target, the loop winds round from, and draws tight from. The
     * lash lands before the hold's own signs on what it holds can show.
     */
    private static final double LASH = 0.25;
    private static final double LOOP_FROM = LASH;
    private static final double TIGHT_FROM = 0.35;
    /** The light running into a driven tower: how far apart its dashes are and how long each, in cells, and its speed in cells a second. */
    private static final double DASH_APART = 1.4;
    private static final double DASH_LONG = 0.4;
    private static final double DASH_SPEED = 1.6;

    private TetherArt() {
    }

    static void paint(Graphics2D g2, TetherCordDraw t) {
        double c = t.cell();
        double fade = 1 - Easing.inOut(t.release());
        if (fade <= 0) {
            return;
        }
        double wide = t.loop() * (1 + THROWN_WIDE * (1 - Easing.out(Math.clamp((t.run() - TIGHT_FROM) / (1 - TIGHT_FROM), 0, 1)))
                + LET_GO_WIDE * Easing.out(t.release()));
        double tall = wide * FLAT;
        // Where the cord meets the loop: the side of the loop facing the tear.
        double dx = t.anchorX() - t.x();
        double dy = t.anchorY() - t.y();
        double heading = Math.atan2(dy / tall, dx / wide);
        double knotX = t.x() + wide * Math.cos(heading);
        double knotY = t.y() + tall * Math.sin(heading);
        // The cord runs out from the tear, and is drawn back into it as it lets go.
        double reach = Easing.out(Math.min(1, t.run() / LASH));
        double back = Easing.inOut(t.release());
        double fromX = t.anchorX();
        double fromY = t.anchorY();
        double toX = fromX + (knotX - fromX) * reach;
        double toY = fromY + (knotY - fromY) * reach;
        double endX = toX + (fromX - toX) * back;
        double endY = toY + (fromY - toY) * back;
        Line2D.Double cord = new Line2D.Double(fromX, fromY, endX, endY);
        Stroke stroke = g2.getStroke();
        slit(g2, fromX, fromY, c * Easing.out(Math.min(1, t.run() * SLIT_OPENS)), fade);
        g2.setStroke(round(HALO * c));
        g2.setColor(ColorAlpha.faded(CORD, HALO_ALPHA * fade));
        g2.draw(cord);
        g2.setStroke(round(BODY * c));
        g2.setColor(ColorAlpha.faded(CORD, fade));
        g2.draw(cord);
        g2.setStroke(round(LINE * c));
        g2.setColor(ColorAlpha.faded(LIGHT, fade));
        g2.draw(cord);
        if (reach < 1) {
            // Light first: the head of the cord as it runs out.
            double head = BODY * c * 1.8;
            g2.setColor(ColorAlpha.faded(LIGHT, fade));
            g2.fill(new Ellipse2D.Double(toX - head, toY - head, 2 * head, 2 * head));
        }
        if (t.run() >= LOOP_FROM) {
            loop(g2, t, wide, tall, Math.toDegrees(heading), fade);
        }
        if (t.onTower() && t.run() >= 1) {
            dashes(g2, t, fromX, fromY, endX, endY, fade);
        }
        g2.setStroke(stroke);
    }

    /** The little tear in the floor the cord comes out of: dark, with a lit lip. */
    private static void slit(Graphics2D g2, double x, double y, double c, double fade) {
        double wide = SLIT * c;
        double tall = wide * FLAT;
        // A lens, pointed at both ends: torn, not cut round.
        Path2D.Double tear = new Path2D.Double();
        tear.moveTo(x - wide, y);
        tear.quadTo(x, y - 2 * tall, x + wide, y);
        tear.quadTo(x, y + 2 * tall, x - wide, y);
        tear.closePath();
        g2.setColor(ColorAlpha.faded(SLIT_DARK, fade));
        g2.fill(tear);
        g2.setStroke(round(LINE * c * 1.4));
        g2.setColor(ColorAlpha.faded(LIGHT, fade));
        g2.draw(tear);
    }

    /** The loop round the foot: its far half in shade, its near half lit; on a tower only the share of its time left. */
    private static void loop(Graphics2D g2, TetherCordDraw t, double wide, double tall, double knotDegrees, double fade) {
        double c = t.cell();
        double x = t.x() - wide;
        double y = t.y() - tall;
        // Java's arcs turn the other way round from the screen's y.
        double start = -knotDegrees;
        // The cord winds round as it arrives; on a tower it unwinds as its time runs out.
        double wound = Easing.out(Math.clamp((t.run() - LOOP_FROM) / (TIGHT_FROM + LASH - LOOP_FROM), 0, 1));
        double sweep = 360 * wound * (t.onTower() ? t.left() : 1);
        if (sweep <= 0) {
            return;
        }
        g2.setStroke(round(BAND * c));
        g2.setColor(ColorAlpha.faded(TONES.shade(), fade));
        g2.draw(new Arc2D.Double(x, y, 2 * wide, 2 * tall, start, sweep, Arc2D.OPEN));
        // The near half lies in front of the foot, in the light.
        double nearFrom = 180;
        double nearSweep = 180;
        g2.setColor(ColorAlpha.faded(CORD, fade));
        g2.draw(clip(x, y, wide, tall, start, sweep, nearFrom, nearSweep));
        g2.setStroke(round(LINE * c));
        g2.setColor(ColorAlpha.faded(LIGHT, fade));
        g2.draw(clip(x, y, wide, tall, start, sweep, nearFrom + 20, nearSweep - 40));
        double knot = BAND * c * 1.1;
        double kx = t.x() + wide * Math.cos(Math.toRadians(knotDegrees));
        double ky = t.y() + tall * Math.sin(Math.toRadians(knotDegrees));
        g2.setColor(ColorAlpha.faded(CORD, fade));
        g2.fill(new Ellipse2D.Double(kx - knot, ky - knot, 2 * knot, 2 * knot));
    }

    /** The part of the arc from {@code start} over {@code sweep} that lies within {@code from} over {@code span}, as an arc. */
    private static Arc2D.Double clip(double x, double y, double wide, double tall, double start, double sweep, double from,
                                     double span) {
        double a0 = Math.max(norm(start), from);
        double end = norm(start) + sweep;
        double a1 = Math.min(end, from + span);
        if (end > 360 && a1 < a0) {
            a0 = from;
            a1 = Math.min(end - 360, from + span);
        }
        return new Arc2D.Double(x, y, 2 * wide, 2 * tall, a0, Math.max(0, a1 - a0), Arc2D.OPEN);
    }

    private static double norm(double degrees) {
        double d = degrees % 360;
        return d < 0 ? d + 360 : d;
    }

    /** The rift's light running along the cord into the tower it drives. */
    private static void dashes(Graphics2D g2, TetherCordDraw t, double fromX, double fromY, double toX, double toY,
                               double fade) {
        double c = t.cell();
        double length = Math.hypot(toX - fromX, toY - fromY);
        if (length <= 0) {
            return;
        }
        double apart = DASH_APART * c;
        double dash = DASH_LONG * c;
        double offset = (t.seconds() * DASH_SPEED * c) % apart;
        g2.setStroke(round(BODY * c * 1.4));
        for (double along = offset - dash; along < length; along += apart) {
            double a = Math.max(0, along) / length;
            double b = Math.min(length, along + dash) / length;
            if (b <= a) {
                continue;
            }
            // Brighter the nearer the tower.
            double strength = fade * (0.35 + 0.65 * b);
            g2.setColor(ColorAlpha.faded(LIGHT, strength));
            g2.draw(new Line2D.Double(fromX + (toX - fromX) * a, fromY + (toY - fromY) * a,
                    fromX + (toX - fromX) * b, fromY + (toY - fromY) * b));
        }
    }

    private static BasicStroke round(double width) {
        return new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }
}
