package td.ui.menu;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.util.Arrays;

/** The board torn open. The tear breathes, and what is broken off circles it, falls in, and comes out where nobody expects it. */
final class RiftScene implements MenuScene {

    private static final int SHARDS = 64;
    private static final double FALL_SECONDS = 15;
    private static final double LONG = 620;
    private static final double LEAN = 0.86;
    /** How far the tear lies left of the scene's middle, so it leaves the card before it reaches the words. */
    private static final double ASIDE = 56;

    private static final Color DEEP = new Color(0x120B1E);
    private static final Color DEEP_LOW = new Color(0x24163A);
    private static final Color STONE = new Color(0x3B2A56);
    private static final Color STONE_LIT = new Color(0xA98AD8);
    private static final Color VIOLET = new Color(0xA05AE6);
    private static final Color PINK = new Color(0xF0A0FF);
    private static final Color WHITE = new Color(0xFFF2FF);
    private static final Color VOID = new Color(0x07040D);

    @Override
    public void paint(Graphics2D g, SceneView view, double seconds) {
        double u = view.unit();
        double x = view.focusX() - ASIDE * u;
        double y = view.focusY() - ASIDE * 0.3 * u;
        double breath = 0.5 + 0.5 * Math.sin(seconds * 1.25);
        SceneInk.backdrop(g, view, DEEP, DEEP_LOW);
        SceneInk.glow(g, x, y, 560 * u, VIOLET, 0.34 + 0.1 * breath);
        paintStreams(g, x, y, u, seconds);
        paintShards(g, x, y, u, seconds, false);
        g.setColor(VIOLET);
        g.fill(tear(x, y, u, 34 + 7 * breath, 1, seconds));
        g.setColor(PINK);
        g.fill(tear(x, y, u, 25 + 6 * breath, 0.93, seconds + 0.35));
        g.setColor(WHITE);
        g.fill(tear(x, y, u, 17 + 5 * breath, 0.84, seconds + 0.7));
        g.setColor(VOID);
        g.fill(tear(x, y, u, 12 + 5 * breath, 0.76, seconds + 1));
        SceneInk.glow(g, x, y, 150 * u, PINK, 0.2 + 0.12 * breath);
        paintShards(g, x, y, u, seconds, true);
    }

    /** A leaning crack, {@code half} units wide each way at its middle and sharp at both ends. */
    private static Path2D.Double tear(double x, double y, double u, double half, double share, double seconds) {
        int joints = 27;
        double[][] left = new double[joints][];
        double[][] right = new double[joints][];
        for (int i = 0; i < joints; i++) {
            double along = 2.0 * i / (joints - 1) - 1;
            double open = Math.pow(1 - Math.abs(along), 1.35);
            double spine = i == 0 || i == joints - 1 ? 0 : (Noise.of(i, 31) - 0.5) * 34 * Math.min(1, Math.abs(along) * 4);
            double sway = Math.sin(seconds * 1.1 + along * 5) * 3 * open;
            double cy = y + along * LONG * share * u;
            double cx = x + (along * LONG * share * -LEAN + spine + sway) * u;
            left[i] = new double[] {cx - half * open * (0.7 + 0.6 * Noise.of(i, 32)) * u, cy};
            right[i] = new double[] {cx + half * open * (0.7 + 0.6 * Noise.of(i, 33)) * u, cy};
        }
        Path2D.Double tear = new Path2D.Double();
        Arrays.stream(left).forEach(corner -> FlatShapes.to(tear, corner[0], corner[1]));
        for (int i = joints - 1; i >= 0; i--) {
            tear.lineTo(right[i][0], right[i][1]);
        }
        tear.closePath();
        return tear;
    }

    /** Arcs of light drawn round and in. */
    private static void paintStreams(Graphics2D g, double x, double y, double u, double seconds) {
        for (int i = 0; i < 15; i++) {
            double at = SceneInk.wrapped(seconds / 9 + Noise.of(i, 50), 1);
            double r = (60 + 640 * Math.pow(1 - at, 1.4)) * u;
            double shown = Easing.inOut(at / 0.2) * Easing.inOut((1 - at) / 0.2);
            double from = Math.toDegrees(-seconds * (0.2 + 0.7 * at) - Noise.of(i, 51) * 7);
            g.setColor(SceneInk.faded(VIOLET, 0.42 * shown));
            g.setStroke(new BasicStroke((float) ((1.5 + 4 * (1 - at)) * u), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(x - r, y - r * 0.72, r * 2, r * 1.44, from, 34 + 46 * Noise.of(i, 52), Arc2D.OPEN));
        }
    }

    private static void paintShards(Graphics2D g, double x, double y, double u, double seconds, boolean isBefore) {
        for (int i = 0; i < SHARDS; i++) {
            double at = SceneInk.wrapped(seconds / FALL_SECONDS + Noise.of(i, 60), 1);
            double angle = Noise.of(i, 61) * 2 * Math.PI + seconds * 0.12 + 3.4 * Math.pow(at, 2.2);
            if (Math.sin(angle) > 0 != isBefore) {
                continue;
            }
            double far = 700 * Math.pow(1 - at, 0.8);
            double size = (7 + 22 * Math.pow(Noise.of(i, 62), 2)) * Easing.inOut(at / 0.12) * Easing.inOut((1 - at) / 0.3) * u;
            double cx = x + Math.cos(angle) * far * u;
            double cy = y + Math.sin(angle) * far * 0.72 * u;
            paintShard(g, cx, cy, size, seconds * (0.4 + Noise.of(i, 63)) + i, SceneInk.near(far, 420), Math.atan2(y - cy, x - cx), i);
        }
    }

    /** A splinter of the floor, its side toward the tear lit by it. */
    private static void paintShard(Graphics2D g, double x, double y, double size, double turn, double lit, double toTear, int seed) {
        if (size < 0.6) {
            return;
        }
        int corners = 5;
        double[][] outline = new double[corners][];
        for (int i = 0; i < corners; i++) {
            double angle = turn + 2 * Math.PI * i / corners;
            double r = size * (0.65 + 0.6 * Noise.of(seed, i + 70));
            outline[i] = new double[] {x + Math.cos(angle) * r, y + Math.sin(angle) * r * 0.85};
        }
        Color body = SceneInk.between(DEEP_LOW, STONE, 0.6 + lit * 0.4);
        for (int i = 0; i < corners; i++) {
            double[] from = outline[i];
            double[] to = outline[(i + 1) % corners];
            double facing = Math.atan2((from[1] + to[1]) / 2 - y, (from[0] + to[0]) / 2 - x);
            double turned = Math.max(0, Math.cos(facing - toTear));
            g.setColor(SceneInk.between(body, STONE_LIT, turned * (0.18 + 0.75 * lit)));
            g.fill(FlatShapes.polygon(new double[] {x, y}, from, to));
        }
    }
}
