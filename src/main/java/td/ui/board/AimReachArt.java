package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.FlatShapes;
import td.ui.paint.HandPen;
import td.ui.paint.SpellLooks;
import td.ui.paint.Stamps;
import td.ui.render.AimDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Line2D;

/** Paints the rounds a spell in hand reaches, looks in, lights and would stand on. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimReachArt {

    private static final float GLOW_WIDTH = 0.8f;
    private static final float FIELD_ALPHA = 0.06f;
    /** A reach's scale of ticks inside its rim: how far in it lies, how long its long and short ticks are, how many a cell. */
    private static final float SCALE_IN = 0.2f;
    private static final float LONG_TICK = 0.13f;
    private static final float SHORT_TICK = 0.06f;
    private static final double TICKS_PER_CELL = 24;
    /** A reach's four darts, pointing in from its rim: how far in their tip lies, and half as wide. */
    private static final float DART = 0.26f;
    private static final float DART_WIDE = 0.12f;
    private static final float EMBLEM = 0.5f;
    private static final float EMBLEM_ALPHA = 0.2f;
    /** The dotted ring of how far a spell looks: a dot against a hairline, the gap in cells. */
    private static final float SEARCH_ALPHA = 0.6f;
    private static final float SEARCH_DOT = 2.2f;
    private static final float SEARCH_GAP = 0.16f;
    private static final float FOOTING_ALPHA = 0.3f;
    private static final int LIGHT_STEPS = 6;

    private record ReachLook(AimInk ink, int radiusSteps) {
    }

    private record SearchLook(int radiusSteps, int scale) {
    }

    private record FootlightLook(AimInk ink, int radiusSteps) {
    }

    private record FootingLook(AimInk ink, int radiusSteps) {
    }

    private record EmblemLook(AimInk ink) {
    }

    private AimReachArt() {
    }

    /** All a spell reaches, and at its middle the spell's own mark, faint, under whoever stands there. */
    static void paintReach(Graphics2D g2, AimDraw.Circle circle, AimInk ink) {
        int scale = ink.scale();
        int steps = ink.steps(circle.radius());
        float radius = ink.pixels(steps);
        float inner = ink.valid() ? 0f : radius - scale * HandPen.HALO;
        Stamps.paintRing(g2, new ReachLook(ink, steps), circle.x(), circle.y(), Math.max(0f, inner),
                radius + scale * HandPen.HALO, g -> {
                    if (ink.valid()) {
                        drawReach(g, radius, ink);
                    } else {
                        HandPen.of(g, scale).line(g, AimInk.circle(0, 0, radius), AimInk.BLOCKED, false, 1f);
                    }
                });
        if (ink.valid()) {
            float size = scale * EMBLEM;
            Stamps.paint(g2, new EmblemLook(ink), circle.x(), circle.y(), size * 1.2, g -> {
                g.scale(size, size);
                g.setColor(ColorAlpha.faded(ink.hue(), EMBLEM_ALPHA));
                g.fill(SpellLooks.mark(ink.spell()));
            });
        }
    }

    private static void drawReach(Graphics2D g, float radius, AimInk ink) {
        int scale = ink.scale();
        Color hue = ink.hue();
        g.setColor(ColorAlpha.faded(hue, FIELD_ALPHA));
        g.fill(AimInk.circle(0, 0, radius));
        float glow = Math.min(radius * 0.7f, scale * GLOW_WIDTH);
        rim(g, radius, glow, ink);
        float in = radius - scale * SCALE_IN;
        g.setStroke(new BasicStroke(HandPen.of(g, scale).hair().getLineWidth()));
        g.setColor(ColorAlpha.faded(hue, 0.5));
        g.draw(AimInk.circle(0, 0, in));
        int quarter = Math.max(2, (int) Math.round(radius / scale * TICKS_PER_CELL / 4));
        for (int i = 0; i < 4 * quarter; i++) {
            double angle = Math.PI * i / (2 * quarter);
            boolean isLong = 2 * i % quarter == 0;
            double from = radius - scale * AimInk.RIM;
            double to = from - scale * (isLong ? LONG_TICK : SHORT_TICK);
            g.setColor(ColorAlpha.faded(hue, isLong ? 0.95 : 0.6));
            g.draw(new Line2D.Double(Math.cos(angle) * from, Math.sin(angle) * from, Math.cos(angle) * to, Math.sin(angle) * to));
        }
        g.setColor(AimInk.WHITE);
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 4 + i * Math.PI / 2;
            g.fill(dart(Math.cos(angle), Math.sin(angle), radius - scale * AimInk.RIM * 1.5, scale));
        }
    }

    private static void rim(Graphics2D g, float radius, float glow, AimInk ink) {
        Shape edge = AimInk.circle(0, 0, radius);
        ink.rim(g, edge, glow, width -> AimInk.between(edge, AimInk.circle(0, 0, radius - width)));
    }

    /** A dart on the direction {@code dx}, {@code dy}, its notched base {@code out} from the origin and its tip nearer. */
    private static Shape dart(double dx, double dy, double out, int scale) {
        double tip = out - scale * DART;
        double wide = scale * DART_WIDE;
        return FlatShapes.polygon(new double[] {dx * tip, dy * tip},
                new double[] {dx * out - dy * wide, dy * out + dx * wide},
                new double[] {dx * (out - scale * DART / 4), dy * (out - scale * DART / 4)},
                new double[] {dx * out + dy * wide, dy * out - dx * wide});
    }

    static void paintSearch(Graphics2D g2, AimDraw.Circle circle, AimInk ink) {
        int scale = ink.scale();
        int steps = ink.steps(circle.radius());
        float radius = ink.pixels(steps);
        Stamps.paintRing(g2, new SearchLook(steps, scale), circle.x(), circle.y(), radius - scale * HandPen.HALO,
                radius + scale * HandPen.HALO, g -> {
                    float dot = HandPen.of(g, scale).hair().getLineWidth() * SEARCH_DOT;
                    g.setStroke(new BasicStroke(dot, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                            new float[] {0f, scale * SEARCH_GAP}, 0f));
                    g.setColor(ColorAlpha.faded(AimInk.WHITE, SEARCH_ALPHA));
                    g.draw(AimInk.circle(0, 0, radius));
                });
    }

    static void paintFootlight(Graphics2D g2, AimDraw.Circle circle, AimInk ink) {
        int scale = ink.scale();
        int steps = ink.steps(circle.radius());
        float radius = ink.pixels(steps);
        Stamps.paint(g2, new FootlightLook(ink, steps), circle.x(), circle.y(), radius * 1.3, g -> {
            g.setColor(ColorAlpha.faded(ink.hue(), 0.07));
            for (int i = 0; i < LIGHT_STEPS; i++) {
                g.fill(AimInk.circle(0, 0, radius * (1.25f - 0.12f * i)));
            }
        });
    }

    static void paintFooting(Graphics2D g2, AimDraw.Circle circle, AimInk ink) {
        int scale = ink.scale();
        int steps = ink.steps(circle.radius());
        float radius = ink.pixels(steps);
        Stamps.paint(g2, new FootingLook(ink, steps), circle.x(), circle.y(), radius + scale * HandPen.HALO, g -> {
            Color hue = ink.hue();
            g.setColor(ColorAlpha.faded(hue, FOOTING_ALPHA));
            g.fill(AimInk.circle(0, 0, radius));
            rim(g, radius, radius / 2, ink);
        });
    }
}
