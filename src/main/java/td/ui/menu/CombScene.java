package td.ui.menu;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** A comb whose honey glows in waves out of one cell, its brood asleep in it and the drones on their rounds together. */
final class CombScene implements MenuScene {

    private static final double CELL = 44;
    private static final double WAVE_SPEED = 150;
    private static final double WAVE_LENGTH = 620;
    private static final int DRONES = 6;
    private static final double LARVAE = 0.055;

    private static final Color WAX = new Color(0x2A1A0C);
    private static final Color WAX_LIT = new Color(0x5E3D16);
    private static final Color HOLLOW = new Color(0x150D07);
    private static final Color HONEY = new Color(0x6A3F0C);
    private static final Color HONEY_LIT = new Color(0xC07A18);
    private static final Color LARVA = new Color(0xE8C98C);
    private static final Color DRONE = new Color(0xF0AF28);
    private static final Color DRONE_DARK = new Color(0x2B1A0A);
    private static final Color DRONE_HEAD = new Color(0x8A5A1C);
    private static final Color WING = new Color(0xFFF0CC);

    @Override
    public void paint(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        double r = CELL * u;
        double stepX = r * 1.5;
        double stepY = r * Math.sqrt(3);
        g.setColor(WAX);
        g.fill(new Rectangle2D.Double(0, 0, view.width(), view.height()));
        int left = (int) Math.floor(-view.focusX() / stepX) - 1;
        int right = (int) Math.ceil((view.width() - view.focusX()) / stepX) + 1;
        int top = (int) Math.floor(-view.focusY() / stepY) - 1;
        int bottom = (int) Math.ceil((view.height() - view.focusY()) / stepY) + 1;
        for (int column = left; column <= right; column++) {
            for (int row = top; row <= bottom; row++) {
                double x = view.focusX() + column * stepX;
                double y = view.focusY() + (row + Math.floorMod(column, 2) * 0.5) * stepY;
                double away = Math.hypot(x - view.focusX(), y - view.focusY()) / u;
                paintCell(g, x, y, r, warmth(away, seconds), column * 131 + row, seconds);
            }
        }
        SceneInk.glow(g, view.focusX(), view.focusY(), 330 * u, HONEY_LIT, 0.2 + 0.08 * Math.sin(seconds * 1.7));
        paintDrones(g, view, seconds);
    }

    private static double warmth(double away, double seconds) {
        double behind = SceneInk.wrapped(seconds * WAVE_SPEED - away + 90, WAVE_LENGTH);
        double wave = SceneInk.near(behind - 130, 130);
        return 0.6 * wave + 0.4 * SceneInk.near(away, 420);
    }

    private static void paintCell(Graphics2D g, double x, double y, double r, double warmth, int seed, double seconds) {
        g.setColor(SceneInk.between(WAX, WAX_LIT, 0.25 + warmth));
        g.fill(FlatShapes.polygon(FlatShapes.hexagon(x, y, r * 0.97, 0, 1)));
        Shape inside = FlatShapes.polygon(FlatShapes.hexagon(x, y + r * 0.04, r * 0.83, 0, 1));
        g.setColor(HOLLOW);
        g.fill(inside);
        double kind = Noise.of(seed);
        if (kind < LARVAE) {
            paintLarva(g, x, y, r, warmth, seconds + seed);
            return;
        }
        double level = 0.72 - 1.5 * Noise.of(seed, 7) + 0.04 * Math.sin(seconds * 1.3 + seed);
        double tilt = 0.05 * Math.sin(seconds * 1.9 + seed * 0.7) * r;
        Path2D.Double honey = honeyIn(x, y + r * 0.04, r * 0.83, y + r * Math.max(-0.8, level), tilt);
        g.setColor(SceneInk.between(HONEY, HONEY_LIT, warmth * 0.85));
        g.fill(honey);
        g.setColor(SceneInk.between(HONEY, HONEY_LIT, 0.22 + warmth));
        g.fill(honeyIn(x + r * 0.1, y - r * 0.08, r * 0.62, y + r * Math.max(-0.8, level) + r * 0.16, tilt));
    }

    /** What of a cell lies under the honey's surface at {@code surface}. */
    private static Path2D.Double honeyIn(double x, double y, double r, double surface, double tilt) {
        double half = r * Math.sqrt(3) / 2;
        double cut = Math.clamp(surface, y - half, y + half);
        double reach = r - Math.abs(cut - y) / Math.sqrt(3);
        Path2D.Double honey = new Path2D.Double();
        double sway = Math.min(Math.abs(tilt), half - Math.abs(cut - y)) * Math.signum(tilt);
        honey.moveTo(x - reach, cut);
        honey.curveTo(x - reach / 3, cut + sway * 2, x + reach / 3, cut - sway * 2, x + reach, cut);
        if (cut < y) {
            honey.lineTo(x + r, y);
        }
        honey.lineTo(x + r / 2, y + half);
        honey.lineTo(x - r / 2, y + half);
        if (cut < y) {
            honey.lineTo(x - r, y);
        }
        honey.closePath();
        return honey;
    }

    /** Curled up in its cell, breathing: a bent body that thins toward its tail, nicked along its back, with a dark head. */
    private static void paintLarva(Graphics2D g, double x, double y, double r, double warmth, double seconds) {
        double fat = r * 0.17 * (1 + 0.05 * Math.sin(seconds * 2.2));
        int parts = 18;
        double[][] outline = new double[2 * parts + 2][];
        for (int i = 0; i <= parts; i++) {
            double along = (double) i / parts;
            double half = fat * (1 - 0.72 * along * along);
            outline[i] = curled(x, y, r, along, half);
            outline[2 * parts + 1 - i] = curled(x, y, r, along, -half);
        }
        g.setColor(SceneInk.between(HOLLOW, LARVA, 0.36 + warmth * 0.4));
        g.fill(FlatShapes.polygon(outline));
        g.setColor(SceneInk.between(HOLLOW, LARVA, 0.12 + warmth * 0.2));
        g.setStroke(new BasicStroke((float) (r * 0.045)));
        for (double along = 0.2; along < 0.9; along += 0.15) {
            double half = fat * (1 - 0.72 * along * along);
            double[] back = curled(x, y, r, along, half);
            double[] in = curled(x, y, r, along + 0.02, half * 0.1);
            g.draw(new Line2D.Double(back[0], back[1], in[0], in[1]));
        }
        double[] head = curled(x, y, r, 0, 0);
        double size = fat * 1.08;
        g.setColor(SceneInk.between(HOLLOW, HONEY_LIT, 0.45 + warmth * 0.3));
        g.fill(new Ellipse2D.Double(head[0] - size, head[1] - size, size * 2, size * 2));
    }

    /** A point {@code out} of the middle line of a larva, {@code along} it from its head. */
    private static double[] curled(double x, double y, double r, double along, double out) {
        double angle = Math.toRadians(50 - 230 * along);
        double bend = r * 0.35 + out;
        return new double[] {x + Math.cos(angle) * bend, y + Math.sin(angle) * bend};
    }

    /** Two files, each close together: one goes round in the card, the other over the whole comb. */
    private static void paintDrones(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        paintFile(g, view.focusX() - 20 * u, view.focusY() + 4 * u, new double[] {105 * u, 48 * u, 14 * u, 45 * u}, 340 * u + seconds * 62 * u, seconds);
        paintFile(g, view.width() * 0.5, view.height() * 0.5, new double[] {view.width() * 0.49, view.height() * 0.47, 17 * u, 54 * u},
                view.width() * 0.75 + seconds * 88 * u, seconds);
    }

    /** Drones on a round, one behind the other. {@code lap} is its half width and height, a drone's size and the way between two. */
    private static void paintFile(Graphics2D g, double x, double y, double[] lap, double gone, double seconds) {
        int steps = 240;
        double[] reached = new double[steps + 1];
        for (int i = 1; i <= steps; i++) {
            double middle = 2 * Math.PI * (i - 0.5) / steps;
            reached[i] = reached[i - 1] + Math.hypot(lap[0] * Math.sin(middle), lap[1] * Math.cos(middle)) * 2 * Math.PI / steps;
        }
        for (int i = 0; i < DRONES; i++) {
            double at = SceneInk.wrapped(gone - i * lap[3], reached[steps]);
            int next = 1;
            while (next < steps && reached[next] < at) {
                next++;
            }
            double share = (at - reached[next - 1]) / (reached[next] - reached[next - 1]);
            double angle = 2 * Math.PI * (next - 1 + share) / steps;
            paintDrone(g, x - lap[0] * Math.cos(angle), y - lap[1] * Math.sin(angle),
                    Math.atan2(-lap[1] * Math.cos(angle), lap[0] * Math.sin(angle)), lap[2], seconds * 34 + i);
        }
    }

    private static void paintDrone(Graphics2D g, double x, double y, double heading, double size, double beat) {
        AffineTransform before = g.getTransform();
        g.setColor(SceneInk.faded(HOLLOW, 0.45));
        g.fill(new Ellipse2D.Double(x - size * 0.9, y + size * 1.3, size * 1.8, size * 0.8));
        g.translate(x, y);
        g.rotate(heading);
        g.scale(size, size);
        Shape body = new Ellipse2D.Double(-1.1, -0.58, 1.75, 1.16);
        g.setColor(DRONE);
        g.fill(body);
        Shape clip = g.getClip();
        g.clip(body);
        g.setColor(DRONE_DARK);
        g.fill(new Rectangle2D.Double(-0.82, -1, 0.26, 2));
        g.fill(new Rectangle2D.Double(-0.32, -1, 0.26, 2));
        g.setClip(clip);
        g.setColor(DRONE_HEAD);
        g.fill(new Ellipse2D.Double(0.38, -0.44, 0.8, 0.88));
        double open = 0.75 + 0.25 * Math.sin(beat);
        for (int side = -1; side <= 1; side += 2) {
            g.setColor(SceneInk.faded(WING, 0.55));
            AffineTransform placed = g.getTransform();
            g.rotate(side * (0.55 + 0.35 * open), 0.1, 0);
            g.fill(new Ellipse2D.Double(-1.15, side * 0.55 - 0.32, 1.25, 0.64));
            g.setTransform(placed);
        }
        g.setTransform(before);
    }
}
