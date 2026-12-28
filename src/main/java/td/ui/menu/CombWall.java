package td.ui.menu;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** The hive's side: a cliff of comb, its brood asleep in it, and in its middle the queen in her amber. Its honey glows once it wakes. */
final class CombWall {

    /** How far right of the scene's middle the comb ends, in units. */
    static final double EDGE = -8;

    private static final double CELL = 27;
    private static final double WAVE_SPEED = 120;
    private static final double WAVE_LENGTH = 520;
    private static final double LARVAE = 0.07;
    /** The amber's middle from the scene's, in units, and its size. */
    private static final double[] AMBER = {-66, -12, 42};

    private static final Color WAX = new Color(0x2A1A0C);
    private static final Color WAX_LIT = new Color(0x5E3D16);
    private static final Color WAX_DEAD = new Color(0x3A3026);
    private static final Color HOLLOW = new Color(0x150D07);
    private static final Color HONEY = new Color(0x6A3F0C);
    private static final Color HONEY_LIT = new Color(0xC07A18);
    private static final Color HONEY_DEAD = new Color(0x2F2419);
    private static final Color LARVA = new Color(0xE8C98C);
    private static final Color[] FACETS = {new Color(0xFFD98A), new Color(0xE09A2E), new Color(0xB86E16), new Color(0x8A4C0E)};
    private static final Color QUEEN = new Color(0x3A1C08);

    /** @param awake how far the hive is awake, 0 to 1 */
    void paint(Graphics2D g, SceneView view, double seconds, double awake) {
        double u = view.unit();
        double r = CELL * u;
        double stepX = r * 1.5;
        double stepY = r * Math.sqrt(3);
        double amberX = view.focusX() + AMBER[0] * u;
        double amberY = view.focusY() + AMBER[1] * u;
        int left = (int) Math.floor(-amberX / stepX) - 1;
        int top = (int) Math.floor(-amberY / stepY) - 1;
        int bottom = (int) Math.ceil((view.height() - amberY) / stepY) + 1;
        for (int column = left; column <= 1; column++) {
            for (int row = top; row <= bottom; row++) {
                double x = amberX + column * stepX;
                double y = amberY + (row + Math.floorMod(column, 2) * 0.5) * stepY;
                double away = Math.hypot(x - amberX, y - amberY) / u;
                if (away > CELL) {
                    paintCell(g, x, y, r, new double[] {warmth(away, seconds) * (0.12 + 0.88 * awake), awake}, column * 131 + row, seconds);
                }
            }
        }
        double breath = 0.5 + 0.5 * Math.sin(seconds * 1.7);
        SceneInk.glow(g, amberX, amberY, 150 * u, HONEY_LIT, 0.34 + 0.06 * breath + 0.22 * awake);
        paintAmber(g, amberX, amberY, AMBER[2] * u, awake);
    }

    /** A cut lump of amber, wider at its foot, with a winged shape asleep in it. */
    private static void paintAmber(Graphics2D g, double x, double y, double r, double awake) {
        double[][] rim = {{-0.2, -1.02}, {0.34, -0.9}, {0.72, -0.42}, {1, 0.42}, {0.82, 0.88}, {-0.8, 0.9}, {-1.02, 0.46}, {-0.76, -0.4}};
        double[][] table = {{-0.1, -0.74}, {0.24, -0.66}, {0.5, -0.26}, {0.66, 0.42}, {0.54, 0.66}, {-0.52, 0.68}, {-0.7, 0.38}, {-0.52, -0.26}};
        int[] tones = {1, 2, 2, 3, 3, 2, 1, 0};
        for (int i = 0; i < rim.length; i++) {
            int next = (i + 1) % rim.length;
            g.setColor(dulled(FACETS[tones[i]], awake));
            g.fill(FlatShapes.polygonAt(new double[][] {rim[i], rim[next], table[next], table[i]}, x, y, r, 1));
        }
        g.setColor(dulled(FACETS[1], awake));
        g.fill(FlatShapes.polygonAt(table, x, y, r, 1));
        paintQueen(g, x, y + r * 0.04, r * 0.96);
    }

    /** A wasp-waisted shape with its wings folded down along a long, banded body. */
    private static void paintQueen(Graphics2D g, double x, double y, double r) {
        g.setColor(SceneInk.faded(QUEEN, 0.34));
        for (int side = -1; side <= 1; side += 2) {
            g.fill(FlatShapes.polygonAt(new double[][] {{side * 0.06, -0.3}, {side * 0.4, -0.12}, {side * 0.52, 0.3}, {side * 0.34, 0.46}, {side * 0.12, 0.02}}, x, y, r, 1));
        }
        g.setColor(SceneInk.faded(QUEEN, 0.85));
        g.setStroke(new BasicStroke((float) (r * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double feeler = new Path2D.Double();
            feeler.moveTo(x + side * r * 0.04, y - r * 0.5);
            feeler.quadTo(x + side * r * 0.1, y - r * 0.68, x + side * r * 0.22, y - r * 0.64);
            g.draw(feeler);
        }
        g.fill(new Ellipse2D.Double(x - r * 0.1, y - r * 0.52, r * 0.2, r * 0.16));
        g.fill(new Ellipse2D.Double(x - r * 0.13, y - r * 0.35, r * 0.26, r * 0.24));
        double[][] bands = {{-0.07, 0.11, 0.17}, {0.09, 0.18, 0.18}, {0.25, 0.18, 0.13}, {0.41, 0.12, 0.02}};
        for (double[] band : bands) {
            g.fill(FlatShapes.polygonAt(new double[][] {{-band[1], band[0]}, {band[1], band[0]}, {band[2], band[0] + 0.13}, {-band[2], band[0] + 0.13}}, x, y, r, 1));
        }
    }

    private static Color dulled(Color tone, double awake) {
        return SceneInk.between(HOLLOW, tone, 0.62 + 0.38 * awake);
    }

    private static double warmth(double away, double seconds) {
        double behind = SceneInk.wrapped(seconds * WAVE_SPEED - away + 90, WAVE_LENGTH);
        double wave = SceneInk.near(behind - 130, 130);
        return 0.6 * wave + 0.4 * SceneInk.near(away, 420);
    }

    private static void paintCell(Graphics2D g, double x, double y, double r, double[] light, int seed, double seconds) {
        double warmth = light[0];
        Color dead = SceneInk.between(WAX, WAX_DEAD, 0.4 + 0.5 * Noise.of(seed, 3));
        g.setColor(SceneInk.between(dead, SceneInk.between(WAX, WAX_LIT, 0.25 + warmth), light[1]));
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
        g.setColor(SceneInk.between(HONEY_DEAD, SceneInk.between(HONEY, HONEY_LIT, warmth * 0.85), light[1]));
        g.fill(honey);
        g.setColor(SceneInk.between(HONEY_DEAD.brighter(), SceneInk.between(HONEY, HONEY_LIT, 0.22 + warmth), light[1]));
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
}
