package td.ui.menu;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Inside the works: great wheels turning each other over a furnace, a slow load on the high road and sparks that cut across. */
final class ForgeScene implements MenuScene {

    private static final double TURN = 0.34;
    /** A wheel is this many units wide to its middle for each of its teeth. */
    private static final double TOOTH = 5.9;
    /** Where in its share of the rim a tooth has its middle. */
    private static final double TOOTH_MIDDLE = 0.4;
    private static final int EMBERS = 54;

    private static final Color WALL = new Color(0x17191D);
    private static final Color WALL_LOW = new Color(0x2C1B16);
    private static final Color SEAM = new Color(0x22252A);
    private static final Color STEEL = new Color(0x3A4250);
    private static final Color STEEL_LIT = new Color(0x74839A);
    private static final Color STEEL_DARK = new Color(0x1C2028);
    private static final Color RUST = new Color(0x7A3E26);
    private static final Color FIRE = new Color(0xEB5F2D);
    private static final Color FIRE_LIT = new Color(0xFFC064);

    /** A wheel's side face, its lit rim and its face, from the back to the front. */
    private static final List<Coat> COATS = List.of(new Coat(0, 9, STEEL_DARK), new Coat(-1.8, -1.8, STEEL_LIT), new Coat(0, 0, STEEL));

    /** Each kind of wheel, cut once. */
    private final Map<Integer, Shape> cuts = new HashMap<>();

    /** One fill of a wheel, moved by a few units. */
    private record Coat(double right, double down, Color color) {
    }

    /** A wheel at a place, turned by {@code turn}. */
    private record Wheel(double x, double y, int teeth, double turn) {

        double radius(double u) {
            return this.teeth * TOOTH * u;
        }

        /** The wheel with {@code teeth} that this one drives, lying in {@code direction}: its teeth stand in this one's gaps. */
        Wheel meshed(int teeth, double direction, double u) {
            double away = this.radius(u) + teeth * TOOTH * u;
            double passed = (direction - this.turn) * this.teeth / (2 * Math.PI) - TOOTH_MIDDLE;
            double met = 0.5 - passed;
            return new Wheel(this.x + Math.cos(direction) * away, this.y + Math.sin(direction) * away, teeth,
                    direction + Math.PI - 2 * Math.PI / teeth * (met + TOOTH_MIDDLE));
        }
    }

    @Override
    public void paint(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        double x = view.focusX();
        double y = view.focusY();
        SceneInk.backdrop(g, view, WALL, WALL_LOW);
        paintPlates(g, view);
        double heat = 0.5 + 0.06 * Math.sin(seconds * 2.3) + 0.04 * Math.sin(seconds * 5.1);
        SceneInk.glow(g, x + 40 * u, view.height() + 40 * u, 640 * u, FIRE, heat);
        paintRoad(g, view, seconds);

        paintRush(g, view, seconds);
        Wheel hub = new Wheel(x, y, 14, seconds * TURN);
        Wheel left = hub.meshed(22, Math.toRadians(154), u);
        Wheel far = left.meshed(27, Math.toRadians(172), u);
        for (Wheel wheel : List.of(far.meshed(24, Math.toRadians(150), u), far, left, hub.meshed(16, Math.toRadians(-28), u),
                hub.meshed(26, Math.toRadians(52), u), hub)) {
            paintWheel(g, wheel, u);
        }
        paintEmbers(g, view, seconds);
    }

    private static void paintPlates(Graphics2D g, SceneView view) {
        double plate = 124 * view.unit();
        g.setColor(SEAM);
        for (double y = plate * 0.4; y < view.height(); y += plate) {
            g.fill(new Rectangle2D.Double(0, y, view.width(), 2));
        }
        for (double x = plate * 0.3; x < view.width(); x += plate) {
            g.fill(new Rectangle2D.Double(x, 0, 2, view.height()));
            for (double y = plate * 0.4; y < view.height(); y += plate) {
                for (int side = 0; side < 4; side++) {
                    double rx = x + (side % 2 == 0 ? 12 : -14) * view.unit();
                    double ry = y + (side < 2 ? 12 : -14) * view.unit();
                    g.fill(new Ellipse2D.Double(rx, ry, 5 * view.unit(), 5 * view.unit()));
                }
            }
        }
    }

    /** The high road: a belt along the top with heavy loads on it. */
    private static void paintRoad(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        double top = 96 * u;
        double step = 250 * u;
        double gone = SceneInk.wrapped(seconds * 34 * u, step);
        for (double x = gone - step; x < view.width() + step; x += step) {
            Shape load = FlatShapes.polygon(new double[] {x, top}, new double[] {x + 10 * u, top - 46 * u}, new double[] {x + 30 * u, top - 58 * u},
                    new double[] {x + 124 * u, top - 58 * u}, new double[] {x + 144 * u, top - 46 * u}, new double[] {x + 154 * u, top});
            g.setColor(SceneInk.between(STEEL_DARK, STEEL, 0.6));
            g.fill(load);
            g.setColor(STEEL_DARK);
            g.fill(FlatShapes.polygon(new double[] {x + 116 * u, top - 46 * u}, new double[] {x + 144 * u, top - 46 * u},
                    new double[] {x + 154 * u, top}, new double[] {x + 120 * u, top}));
            g.setColor(SceneInk.between(STEEL, STEEL_LIT, 0.4));
            g.fill(FlatShapes.polygon(new double[] {x + 10 * u, top - 46 * u}, new double[] {x + 30 * u, top - 58 * u},
                    new double[] {x + 124 * u, top - 58 * u}, new double[] {x + 144 * u, top - 46 * u}));
            g.setColor(RUST);
            g.fill(FlatShapes.polygon(new double[] {x + 4.5 * u, top - 21 * u}, new double[] {x + 118 * u, top - 21 * u},
                    new double[] {x + 119 * u, top - 9 * u}, new double[] {x + 2 * u, top - 9 * u}));
        }
        g.setColor(STEEL_DARK);
        g.fill(new Rectangle2D.Double(0, top, view.width(), 18 * u));
        g.setColor(STEEL);
        g.fill(new Rectangle2D.Double(0, top, view.width(), 4 * u));
        double link = 31.25 * u;
        for (double x = SceneInk.wrapped(seconds * 34 * u, link) - link; x < view.width(); x += link) {
            g.fill(new Rectangle2D.Double(x, top + 8 * u, 16 * u, 5 * u));
        }
    }

    private void paintWheel(Graphics2D g, Wheel wheel, double u) {
        double r = wheel.radius(u);
        Shape cut = this.cuts.computeIfAbsent(wheel.teeth, teeth -> cut(teeth, teeth * TOOTH));
        AffineTransform before = g.getTransform();
        for (Coat coat : COATS) {
            g.translate(wheel.x + coat.right * u, wheel.y + coat.down * u);
            g.rotate(wheel.turn);
            g.scale(u, u);
            g.setColor(coat.color);
            g.fill(cut);
            g.setTransform(before);
        }
        g.setColor(RUST);
        g.fill(new Ellipse2D.Double(wheel.x - r * 0.13, wheel.y - r * 0.13, r * 0.26, r * 0.26));
    }

    /** A wheel of {@code r} units round its own middle, with a toothed rim, three spokes across it and a hub. */
    private static Shape cut(int teeth, double r) {
        Area wheel = new Area(cog(teeth, r + 5, 11));
        wheel.subtract(new Area(new Ellipse2D.Double(-r * 0.62, -r * 0.62, r * 1.24, r * 1.24)));
        for (int i = 0; i < 3; i++) {
            Area spoke = new Area(new Rectangle2D.Double(-r * 0.7, -r * 0.09, r * 1.4, r * 0.18));
            spoke.transform(AffineTransform.getRotateInstance(Math.PI / 3 * i));
            wheel.add(spoke);
        }
        wheel.add(new Area(new Ellipse2D.Double(-r * 0.25, -r * 0.25, r * 0.5, r * 0.5)));
        return new Path2D.Double(wheel);
    }

    private static Shape cog(int teeth, double r, double depth) {
        Path2D.Double cog = new Path2D.Double();
        double[] shares = {0.1, 0.24, 0.56, 0.7};
        for (int i = 0; i < teeth; i++) {
            for (int k = 0; k < shares.length; k++) {
                double angle = 2 * Math.PI * (i + shares[k]) / teeth;
                double out = k == 1 || k == 2 ? r : r - depth;
                FlatShapes.to(cog, Math.cos(angle) * out, Math.sin(angle) * out);
            }
        }
        cog.closePath();
        return cog;
    }

    /** The rush: sparks that shoot down across everything, a few at once. */
    private static void paintRush(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        for (int i = 0; i < 7; i++) {
            double length = 1.9 + 0.8 * Noise.of(i, 1);
            double at = SceneInk.wrapped(seconds / length + Noise.of(i, 2), 1) * 1.4 - 0.15;
            double lane = view.width() * (0.06 + 0.15 * i);
            double y = at * view.height();
            double x = lane - at * 150 * u;
            double tail = 150 * u;
            g.setColor(SceneInk.faded(FIRE, 0.5));
            g.fill(FlatShapes.sliver(x, y, x + tail * 0.196, y - tail, 9 * u));
            g.setColor(FIRE_LIT);
            g.fill(FlatShapes.sliver(x, y, x + tail * 0.09, y - tail * 0.46, 5 * u));
        }
    }

    private static void paintEmbers(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        for (int i = 0; i < EMBERS; i++) {
            double at = SceneInk.wrapped(seconds / (5 + 5 * Noise.of(i, 11)) + Noise.of(i, 12), 1);
            double x = view.width() * Noise.of(i, 13) + Math.sin(seconds * 1.4 + i) * 16 * u;
            double y = view.height() * (1.03 - at * 0.95);
            double size = (2 + 3.2 * Noise.of(i, 14)) * (1 - at) * u;
            g.setColor(SceneInk.between(FIRE_LIT, FIRE, at * 1.6));
            g.fill(FlatShapes.diamond(x, y, size, size * 1.3));
        }
    }
}
