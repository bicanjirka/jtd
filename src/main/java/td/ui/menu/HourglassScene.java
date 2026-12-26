package td.ui.menu;

import td.ui.paint.Easing;
import td.ui.paint.Noise;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.function.DoubleUnaryOperator;

/** Dusk over dunes, seen through an hourglass as large as the sky. Its sand falls, and now and then the hour is turned back. */
final class HourglassScene implements MenuScene {

    private static final double HOUR = 9;
    private static final double TURNS_AT = 5.6;
    private static final double TURNS_FOR = 3.2;
    private static final double FALL = 330;
    private static final int GRAINS = 46;
    /** How high the sand still stands over the waist. */
    private static final double SAND_LEFT = 150;
    /** How far its surface sinks in a second. */
    private static final double SINKS = 10;

    private static final Color SKY = new Color(0x0E2024);
    private static final Color SKY_LOW = new Color(0x2C4A4C);
    private static final Color SUN = new Color(0xFFC890);
    private static final Color GLASS = new Color(0x8CD7E1);
    private static final Color SAND = new Color(0xC98F56);
    private static final Color SAND_LIT = new Color(0xF2C48C);
    private static final Color SAND_DARK = new Color(0x6E4C34);
    private static final Color[] DUNES = {new Color(0x27413F), new Color(0x1D3132), new Color(0x142325)};

    @Override
    public void paint(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        double x = view.focusX();
        double waist = view.focusY();
        double floor = view.height() - 20 * u;
        SceneInk.backdrop(g, view, SKY, SKY_LOW);
        SceneInk.glow(g, x - 330 * u, view.height() * 0.62, 420 * u, SUN, 0.3);
        for (int i = 0; i < DUNES.length; i++) {
            paintDune(g, view, i, seconds);
        }
        paintWind(g, view, seconds);

        DoubleUnaryOperator half = y -> glassHalf((y - waist) / u) * u;
        g.setColor(SceneInk.faded(GLASS, 0.09));
        g.fill(between(x, -30 * u, view.height() + 30.0, half));

        double run = run(seconds);
        double turning = turning(seconds);
        double drop = run * SINKS * u;
        Path2D.Double upper = between(x, waist - SAND_LEFT * u + drop, waist, half);
        g.setColor(SAND);
        g.fill(upper);
        paintDip(g, x, waist - SAND_LEFT * u + drop, half, u);

        paintStream(g, x, waist, floor, run * FALL, turning, u);
        paintHeap(g, x, floor + 30 * u, half, run, u);
        SceneInk.glow(g, x, waist, 150 * u, GLASS, turning * 0.6);
        g.setColor(SceneInk.faded(GLASS, 0.75));
        g.setStroke(new BasicStroke((float) (3 * u)));
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double wall = new Path2D.Double();
            wall.moveTo(x + side * half.applyAsDouble(-30 * u), -30 * u);
            for (double y = -24 * u; y < view.height() + 30.0; y += 6 * u) {
                wall.lineTo(x + side * half.applyAsDouble(y), y);
            }
            g.draw(wall);
        }
    }

    /** The hour is turned back most strongly in the middle of that, which is the middle of the sound too. */
    @Override
    public long beatsBy(double seconds) {
        return 1 + (long) Math.floor((seconds - TURNS_AT - TURNS_FOR / 4) / HOUR);
    }

    /** How long the sand has run since the hour began, in seconds: forward, then back to where it was while it is turned. */
    private static double run(double seconds) {
        double into = SceneInk.wrapped(seconds, HOUR);
        double held = Math.clamp((into - TURNS_AT) / TURNS_FOR, 0, 1);
        // The way back starts and ends without a jerk.
        return into - HOUR * (held - Math.sin(2 * Math.PI * held) / (2 * Math.PI));
    }

    /** How strongly the hour is being turned back, 0 to 1. */
    private static double turning(double seconds) {
        double held = Math.clamp((SceneInk.wrapped(seconds, HOUR) - TURNS_AT) / TURNS_FOR, 0, 1);
        return (1 - Math.cos(2 * Math.PI * held)) / 2;
    }

    /** Half the glass's width {@code down} units below its waist. */
    private static double glassHalf(double down) {
        double away = Math.abs(down);
        return 7 + 235 * Easing.inOut(away / 330);
    }

    /** The inside of the glass from {@code top} to {@code bottom}. */
    private static Path2D.Double between(double x, double top, double bottom, DoubleUnaryOperator half) {
        Path2D.Double inside = new Path2D.Double();
        double step = (bottom - top) / 40;
        inside.moveTo(x - half.applyAsDouble(top), top);
        for (int i = 1; i <= 40; i++) {
            inside.lineTo(x - half.applyAsDouble(top + step * i), top + step * i);
        }
        for (int i = 40; i >= 0; i--) {
            inside.lineTo(x + half.applyAsDouble(top + step * i), top + step * i);
        }
        inside.closePath();
        return inside;
    }

    /** The hollow the sand runs out of. */
    private static void paintDip(Graphics2D g, double x, double y, DoubleUnaryOperator half, double u) {
        double wide = half.applyAsDouble(y);
        Path2D.Double dip = new Path2D.Double();
        dip.moveTo(x - wide, y);
        dip.quadTo(x, y + 34 * u, x + wide, y);
        dip.quadTo(x, y + 12 * u, x - wide, y);
        g.setColor(SAND_LIT);
        g.fill(dip);
        Path2D.Double hollow = new Path2D.Double();
        hollow.moveTo(x - wide, y);
        hollow.quadTo(x, y + 12 * u, x + wide, y);
        hollow.closePath();
        g.setColor(SAND_DARK);
        g.fill(hollow);
    }

    private static void paintStream(Graphics2D g, double x, double top, double bottom, double fallen, double turning, double u) {
        Color grain = SceneInk.between(SAND_LIT, GLASS, turning * 0.8);
        // Turned back, the stream breaks up into what flies up the glass.
        g.setColor(SceneInk.faded(SAND, 0.8 * (1 - turning * 0.85)));
        g.fill(new Rectangle2D.Double(x - 2.4 * u, top, 4.8 * u, bottom - top));
        double span = (bottom - top) / u;
        g.setStroke(new BasicStroke((float) (2.4 * u), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < GRAINS; i++) {
            double down = SceneInk.wrapped(fallen * (0.85 + 0.3 * Noise.of(i)) + Noise.of(i, 3) * span, span);
            double spread = (2 + 7 * down / span) * (Noise.of(i, 5) * 2 - 1);
            double y = top + down * u;
            double shown = SceneInk.near(down / span - 0.5, 0.5) * 0.7 + 0.3;
            g.setColor(SceneInk.faded(grain, shown));
            g.draw(new Line2D.Double(x + spread * u, y, x + spread * u, y + (9 + 26 * turning) * u));
        }
    }

    private static void paintHeap(Graphics2D g, double x, double floor, DoubleUnaryOperator half, double run, double u) {
        double tall = (100 + 6 * run) * u;
        Path2D.Double heap = new Path2D.Double();
        double wide = half.applyAsDouble(floor);
        heap.moveTo(x - wide, floor);
        heap.curveTo(x - wide * 0.45, floor - tall * 0.35, x - wide * 0.12, floor - tall, x, floor - tall);
        heap.curveTo(x + wide * 0.12, floor - tall, x + wide * 0.45, floor - tall * 0.35, x + wide, floor);
        heap.closePath();
        g.setColor(SAND);
        g.fill(heap);
        Path2D.Double shade = new Path2D.Double();
        shade.moveTo(x, floor - tall);
        shade.curveTo(x + wide * 0.12, floor - tall, x + wide * 0.45, floor - tall * 0.35, x + wide, floor);
        shade.lineTo(x + wide * 0.2, floor);
        shade.closePath();
        g.setColor(SAND_DARK);
        g.fill(shade);
        SceneInk.glow(g, x, floor - tall, 34 * u, SAND_LIT, 0.55);
        g.setColor(SAND_LIT);
        g.fill(new Ellipse2D.Double(x - 9 * u, floor - tall - 3 * u, 18 * u, 7 * u));
    }

    private static void paintDune(Graphics2D g, SceneView view, int layer, double seconds) {
        double u = view.unit();
        double base = view.height() * (0.42 + 0.2 * layer);
        double drift = seconds * (5 + 6 * layer);
        Path2D.Double dune = new Path2D.Double();
        dune.moveTo(-10, view.height() + 10.0);
        for (double x = -10; x <= view.width() + 20; x += 10) {
            dune.lineTo(x, base + ridge(x / u + drift + layer * 400, layer) * u);
        }
        dune.lineTo(view.width() + 20.0, view.height() + 10.0);
        dune.closePath();
        g.setColor(DUNES[layer]);
        g.fill(dune);
    }

    /** A long slope up and a short one down, as the wind leaves them. */
    private static double ridge(double x, int layer) {
        double length = 520 - 90 * layer;
        double share = SceneInk.wrapped(x, length) / length;
        double rise = share < 0.7 ? Easing.inOut(share / 0.7) : 1 - Easing.inOut((share - 0.7) / 0.3);
        return -rise * (54 - 8 * layer) + Math.sin(x / 210) * 12;
    }

    /** Sand carried off the dunes. */
    private static void paintWind(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        g.setStroke(new BasicStroke((float) (1.6 * u), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 22; i++) {
            double span = view.width() + 300 * u;
            double x = view.width() + 150 * u - SceneInk.wrapped((seconds + 40) * (70 + 60 * Noise.of(i, 1)) * u + Noise.of(i, 2) * span, span);
            double y = view.height() * (0.38 + 0.6 * Noise.of(i, 4)) + Math.sin(seconds * 0.8 + i) * 6 * u;
            double length = (50 + 70 * Noise.of(i, 6)) * u;
            Path2D.Double gust = new Path2D.Double();
            gust.moveTo(x, y);
            gust.curveTo(x + length * 0.35, y - 6 * u, x + length * 0.65, y + 5 * u, x + length, y);
            g.setColor(SceneInk.faded(SAND_LIT, 0.16 + 0.12 * Noise.of(i, 8)));
            g.draw(gust);
        }
    }
}
