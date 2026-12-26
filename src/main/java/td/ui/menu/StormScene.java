package td.ui.menu;

import td.ui.paint.BoltShapes;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A ridge under a storm: rain and low clouds, and the two that answer each other, the lightning first and then the thunder. */
final class StormScene implements MenuScene {

    private static final double BEAT = 3.6;
    private static final double STRIKES_AT = 0.5;
    private static final double THUNDER_AFTER = 1.1;
    /** Where the strikes are as the place begins to move: at rest the card shows the strike itself. */
    private static final double BEGINS_AT = STRIKES_AT + 0.12;
    /** A thunder rings on for longer than one beat. */
    private static final int STRIKES_A_THUNDER = 2;
    private static final int DROPS = 190;

    private static final int LAYERS = 3;

    private static final Color SKY = new Color(0x121A2E);
    private static final Color SKY_LOW = new Color(0x2F3E63);
    private static final Color LIGHTNING = new Color(0xFFE27A);
    private static final Color LIGHTNING_CORE = new Color(0xFFFBE6);
    private static final Color THUNDER = new Color(0x5F73EB);
    private static final Color RAIN = new Color(0xB4C6F5);
    private static final Color[] CLOUDS = {new Color(0x35436A), new Color(0x27324F), new Color(0x1B2439)};
    private static final Color[] RIDGES = {new Color(0x243152), new Color(0x182239), new Color(0x0E1526)};

    /** Each cloud, cut once round its own middle, in units. */
    private final Map<Integer, Shape> clouds = new HashMap<>();

    @Override
    public void paint(Graphics2D g, SceneView view, double seconds) {
        double since = seconds + BEGINS_AT;
        double u = view.unit();
        double phase = SceneInk.wrapped(since, BEAT);
        int strike = (int) Math.floor(since / BEAT);
        double flash = flare(phase - STRIKES_AT);
        double roll = flare((phase - STRIKES_AT - THUNDER_AFTER) / 1.7);
        double struckX = view.focusX();
        double cloudY = view.focusY() - 150 * u;

        SceneInk.backdrop(g, view, SKY, SKY_LOW);
        SceneInk.glow(g, struckX, view.focusY() - 30 * u, 520 * u, LIGHTNING, flash * 0.2);
        SceneInk.glow(g, view.width() * 0.62, 60 * u, 620 * u, THUNDER, 0.16 + roll * 0.42);
        paintRidge(g, view, 0, flash, struckX);
        this.paintClouds(g, view, 0, seconds, flash, roll * 0.8);
        paintRidge(g, view, 1, flash, struckX);
        this.paintBolt(g, view, struckX, cloudY, phase - STRIKES_AT, strike);
        this.paintClouds(g, view, 1, seconds, flash, roll);
        paintRidge(g, view, 2, flash, struckX);
        this.paintClouds(g, view, 2, seconds, flash * 0.6, roll * 0.7);
        paintRain(g, view, seconds, flash);
    }

    @Override
    public long beatsBy(double seconds) {
        return 1 + (long) Math.floor((seconds + BEGINS_AT - STRIKES_AT - THUNDER_AFTER) / (BEAT * STRIKES_A_THUNDER));
    }

    /** A light that is there at once and dies away. */
    private static double flare(double since) {
        if (since < 0) {
            return 0;
        }
        double struck = Easing.inOut(since / 0.05);
        return struck * Math.pow(1 - Easing.clamp01(since / 0.95), 2);
    }

    private void paintBolt(Graphics2D g, SceneView view, double x, double top, double since, int strike) {
        double life = 0.7;
        if (since < 0 || since > life) {
            return;
        }
        double u = view.unit();
        double foot = view.focusY() - 32 * u;
        int joints = 9;
        double[][] bolt = new double[joints][];
        for (int i = 0; i < joints; i++) {
            double down = (double) i / (joints - 1);
            double aside = i == joints - 1 ? 0 : (Noise.of(strike * 17, i) - 0.5) * 64 * u * (1 - down * 0.4) * Math.min(1, down * 4 + 0.4);
            bolt[i] = new double[] {x + aside, top + (foot - top) * down};
        }
        double thin = 1 - Easing.inOut(since / life);
        double reach = Easing.out(since / 0.09);
        Shape clip = g.getClip();
        g.clip(new Rectangle2D.Double(0, 0, view.width(), top + (foot - top) * reach));
        g.setColor(SceneInk.faded(LIGHTNING, 0.35 * thin));
        g.fill(BoltShapes.band(bolt, at -> (13 - 6 * at) * u * thin));
        g.setColor(LIGHTNING);
        g.fill(BoltShapes.band(bolt, at -> (5.6 - 3 * at) * u * thin));
        g.setColor(LIGHTNING_CORE);
        g.fill(BoltShapes.band(bolt, at -> (2.6 - 1.6 * at) * u * thin));
        double[] joint = bolt[3];
        double side = Noise.of(strike, 9) < 0.5 ? -1 : 1;
        double[][] fork = {joint, {joint[0] + side * 26 * u, joint[1] + 22 * u}, {joint[0] + side * 34 * u, joint[1] + 48 * u},
                {joint[0] + side * 62 * u, joint[1] + 72 * u}};
        g.setColor(LIGHTNING);
        g.fill(BoltShapes.band(fork, at -> (3.2 - 2.9 * at) * u * thin));
        g.setClip(clip);
        SceneInk.glow(g, x, foot, 90 * u, LIGHTNING, thin * 0.8 * reach);
    }

    /** The peaks of ridge {@code layer} from left to right, one of the middle ridge's right at the scene's middle. */
    private static List<double[]> peaks(SceneView view, int layer) {
        double u = view.unit();
        double step = new double[] {150, 215, 260}[layer] * u;
        double foot = view.focusY() + new double[] {70, 118, 236}[layer] * u;
        double shift = new double[] {0.5, 0, 0.42}[layer] * step;
        int first = (int) Math.floor(-view.focusX() / step) - 2;
        int last = (int) Math.ceil((view.width() - view.focusX()) / step) + 1;
        ArrayList<double[]> peaks = new ArrayList<>();
        for (int i = first; i <= last; i++) {
            boolean isStruck = layer == 1 && i == 0;
            double aside = isStruck ? 0 : (Noise.of(i + 40, layer) - 0.5) * step * 0.4;
            double tall = (isStruck ? 152 : new double[] {96, 70, 84}[layer] + 58 * Noise.of(i + 40, layer + 5)) * u;
            peaks.add(new double[] {view.focusX() + shift + i * step + aside, foot - tall});
        }
        return peaks;
    }

    /** Peaks cut in two planes each: the one toward the sky's light and the one turned from it. */
    private static void paintRidge(Graphics2D g, SceneView view, int layer, double flash, double struckX) {
        double u = view.unit();
        double low = view.height() + 10.0;
        for (double[] peak : peaks(view, layer)) {
            double tall = low - peak[1];
            double lit = flash * SceneInk.near(peak[0] - struckX, 420 * u);
            double[] top = {peak[0], peak[1]};
            double[] leftKnee = {peak[0] - 44 * u, peak[1] + 62 * u};
            double[] rightKnee = {peak[0] + 38 * u, peak[1] + 46 * u};
            double[] left = {peak[0] - 60 * u - tall * 0.62, low};
            double[] right = {peak[0] + 56 * u + tall * 0.66, low};
            g.setColor(SceneInk.between(RIDGES[layer], THUNDER, lit * 0.12));
            g.fill(FlatShapes.polygon(top, rightKnee, right, left, leftKnee));
            g.setColor(SceneInk.between(SceneInk.between(RIDGES[layer], SKY_LOW, 0.55), LIGHTNING_CORE, lit * 0.17));
            g.fill(FlatShapes.polygon(top, new double[] {peak[0] + 6 * u, peak[1] + 34 * u}, new double[] {peak[0] - 12 * u, peak[1] + 70 * u},
                    new double[] {peak[0] + 4 * u, peak[1] + 128 * u}, new double[] {peak[0] - 30 * u, low}, left, leftKnee));
            if (layer < 2) {
                g.setColor(SceneInk.between(SceneInk.between(RAIN, RIDGES[layer], 0.45), LIGHTNING_CORE, lit * 0.7));
                g.fill(FlatShapes.polygon(top, new double[] {peak[0] + 17 * u, peak[1] + 20.6 * u}, new double[] {peak[0] + 6 * u, peak[1] + 17 * u},
                        new double[] {peak[0] - 3 * u, peak[1] + 29 * u}, new double[] {peak[0] - 11 * u, peak[1] + 20 * u},
                        new double[] {peak[0] - 22 * u, peak[1] + 31 * u}));
            }
        }
    }

    private void paintClouds(Graphics2D g, SceneView view, int layer, double seconds, double flash, double roll) {
        double u = view.unit();
        double span = view.width() + 560 * u;
        int count = 5;
        for (int i = 0; i < count; i++) {
            double drift = seconds * (12 + 9 * layer) * u;
            double x = SceneInk.wrapped(drift + (i + 0.5 * Noise.of(i, layer)) * span / count, span) - 280 * u;
            double y = (layer == 1 ? view.focusY() - 172 * u : (18 + 44 * layer) * u) + Noise.of(i, layer + 20) * 34 * u;
            double half = 150 + 60 * Noise.of(i, layer + 40);
            Shape cloud = this.clouds.computeIfAbsent(i * LAYERS + layer, kind -> new Path2D.Double(cloud(half, kind)));
            double thunder = roll * (0.35 + 0.65 * SceneInk.near(x - view.width() * 0.62, 620 * u));
            Color body = SceneInk.between(SceneInk.between(CLOUDS[layer], RAIN, flash * 0.17), THUNDER, thunder * 0.55);
            AffineTransform before = g.getTransform();
            g.translate(x, y);
            g.scale(u, u);
            g.setColor(SceneInk.between(body, RAIN, 0.14 + 0.2 * thunder));
            g.fill(cloud);
            g.translate(3, 7);
            g.setColor(body);
            g.fill(cloud);
            g.setTransform(before);
        }
    }

    private static Area cloud(double half, int seed) {
        Area cloud = new Area();
        for (int i = 0; i < 7; i++) {
            double across = (i - 3) / 3.0;
            double r = half * (0.24 + 0.2 * (1 - across * across) + 0.07 * Noise.of(seed, i));
            double cx = across * half * 0.95;
            double cy = (Noise.of(seed, i + 9) - 0.5) * half * 0.14;
            cloud.add(new Area(new Ellipse2D.Double(cx - r, cy - r * 0.62, r * 2, r * 1.24)));
        }
        return cloud;
    }

    private static void paintRain(Graphics2D g, SceneView view, double seconds, double flash) {
        double u = view.unit();
        double tall = view.height() + 120 * u;
        double span = view.width() + 260 * u;
        for (int near = 0; near < 2; near++) {
            g.setColor(SceneInk.faded(RAIN, (near == 0 ? 0.16 : 0.3) + flash * 0.2));
            g.setStroke(new BasicStroke((float) ((near == 0 ? 1 : 1.7) * u)));
            double length = (near == 0 ? 20 : 34) * u;
            for (int i = near; i < DROPS; i += 2) {
                double fallen = SceneInk.wrapped(Noise.of(i, 2) * tall + seconds * (near == 0 ? 520 : 780) * (0.9 + 0.2 * Noise.of(i, 5)) * u, tall);
                double x = SceneInk.wrapped(Noise.of(i, 3) * span - fallen * 0.28, span) - 20 * u;
                double y = fallen - 60 * u;
                g.draw(new Line2D.Double(x, y, x - length * 0.28, y + length));
            }
        }
    }
}
