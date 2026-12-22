package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.StillPictures;
import td.ui.paint.TowerLooks;
import td.ui.render.EffectLook;
import td.ui.render.PlaneDraw;
import td.ui.render.PlaneShadowDraw;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * An Air Strike's plane seen from above: a twin-engined bomber in the Mortar's colour, straight wings with an engine on
 * each, a round body lit on the side toward the board's light and a tailplane, high over its shadow, which lies on the
 * ground under what stands as the veil of whatever is lobbed. Its shells drop from its belly and fall onto its shadow.
 */
final class PlaneArt {

    private static final Color BODY = TowerLooks.color(TowerLook.MORTAR);
    private static final Color LIT = BeingPainter.mix(BODY, Color.WHITE, 0.3);
    private static final Color SHADE = BeingPainter.mix(BODY, MortarWorks.BORE, 0.37);
    private static final Color GLASS = BeingPainter.mix(MortarWorks.BORE, MortarWorks.GUN, 0.4);
    /** Half the box round the plane at any heading, in spans: its tail corners lie past half a span from its middle. */
    private static final float REACH = 0.56f;
    /** Its shadow is the lobbed things' veil, laid lighter: it is large, and only tells the way it flies. */
    private static final double SHADOW_STRENGTH = 0.6;
    /** The board's light falls from the top left: the side of a round mass facing it is lit. */
    private static final double LIGHT_X = -1;
    private static final double LIGHT_Y = -1;

    /** Its parts on a span of one, nose toward +x: each half outline from nose to tail, mirrored across the spine. */
    private static final double[][] BODY_HALF = {{0.47, 0}, {0.42, 0.045}, {0.3, 0.07}, {-0.05, 0.07}, {-0.4, 0.04},
            {-0.52, 0.02}, {-0.55, 0}};
    private static final double[][] WING_HALF = {{0.13, 0.06}, {0.07, 0.5}, {-0.05, 0.5}, {-0.11, 0.06}};
    private static final double[][] TAIL_HALF = {{-0.38, 0.03}, {-0.43, 0.2}, {-0.5, 0.2}, {-0.52, 0.02}};
    /** An engine on each wing: how far out, where it starts and ends, and how wide. */
    private static final double ENGINE_OUT = 0.21;
    private static final double ENGINE_FRONT = 0.26;
    private static final double ENGINE_BACK = -0.13;
    private static final double ENGINE_HALF = 0.045;
    private static final double[][] GLASS_HALF = {{0.41, 0}, {0.37, 0.03}, {0.3, 0.035}, {0.28, 0}};

    private static final Shape BODY_LIT = half(BODY_HALF, 1);
    private static final Shape BODY_SHADE = half(BODY_HALF, -1);
    private static final Shape WINGS = whole(WING_HALF);
    private static final Shape TAIL = whole(TAIL_HALF);
    private static final Shape GLASS_SHAPE = whole(GLASS_HALF);
    /** The engine left of the spine, then the right one: each its two halves, its left one first. */
    private static final Shape[][] ENGINES = {engine(-ENGINE_OUT), engine(ENGINE_OUT)};
    private static final Shape SHADOW = shadow();

    private PlaneArt() {
    }

    /** Painted once and placed while it holds still: through a boss's turn the plane hangs where it is. */
    static void paint(Graphics2D g2, PlaneDraw plane) {
        StillPictures.paint(g2, plane, () -> reach(plane.x(), plane.y() - plane.high(), plane.span()), g -> {
            if (plane.shown() >= 1f) {
                smooth(g, () -> body(g, plane));
            } else if (plane.shown() > 0f) {
                Rectangle2D reach = reach(plane.x(), plane.y() - plane.high(), plane.span());
                ThinningLayer.fade(g, reach, plane.shown(), faded -> smooth(faded, () -> body(faded, plane)));
            }
        });
    }

    /** Its shadow on the ground, the whole plane's outline as one veil. */
    static void paintShadow(Graphics2D g2, PlaneShadowDraw shadow) {
        StillPictures.paint(g2, shadow, () -> reach(shadow.x(), shadow.y(), shadow.span()), g -> smooth(g, () -> {
            Color veil = EffectLooks.color(EffectLook.LOB_SHADOW);
            AffineTransform board = g.getTransform();
            g.translate(shadow.x(), shadow.y());
            g.rotate(shadow.heading());
            g.scale(shadow.span(), shadow.span());
            g.setColor(ColorAlpha.withAlpha(veil, (int) Math.round(veil.getAlpha() * SHADOW_STRENGTH)));
            g.fill(SHADOW);
            g.setTransform(board);
        }));
    }

    /** The box round a plane of {@code span} centred on {@code x, y}, at any heading. */
    private static Rectangle2D reach(float x, float y, float span) {
        float half = span * REACH;
        return new Rectangle2D.Float(x - half - 2, y - half - 2, 2 * half + 4, 2 * half + 4);
    }

    private static void smooth(Graphics2D g2, Runnable drawing) {
        Object hint = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawing.run();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, hint);
    }

    /** The plane itself, high over its shadow: its round body lit on the side the light comes from. */
    private static void body(Graphics2D g2, PlaneDraw plane) {
        AffineTransform board = g2.getTransform();
        g2.translate(plane.x(), plane.y() - plane.high());
        g2.rotate(plane.heading());
        g2.scale(plane.span(), plane.span());
        // The side across the spine, rotated with the plane, that faces the light.
        boolean rightLit = -Math.sin(plane.heading()) * LIGHT_X + Math.cos(plane.heading()) * LIGHT_Y > 0;
        g2.setColor(BODY);
        g2.fill(WINGS);
        g2.fill(TAIL);
        for (int side = 0; side < ENGINES.length; side++) {
            boolean lit = side > 0 == rightLit;
            Color near = lit ? LIT : BODY;
            Color far = lit ? BODY : SHADE;
            Shape[] halves = ENGINES[side];
            for (int half = 0; half < halves.length; half++) {
                g2.setColor(half > 0 == rightLit ? near : far);
                g2.fill(halves[half]);
            }
        }
        g2.setColor(rightLit ? LIT : SHADE);
        g2.fill(BODY_LIT);
        g2.setColor(rightLit ? SHADE : LIT);
        g2.fill(BODY_SHADE);
        g2.setColor(GLASS);
        g2.fill(GLASS_SHAPE);
        g2.setTransform(board);
    }

    /** An engine {@code out} across the spine: its two halves, its left one first. */
    private static Shape[] engine(double out) {
        Shape[] halves = new Shape[2];
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double half = new Path2D.Double();
            half.moveTo(ENGINE_FRONT, out);
            half.lineTo(ENGINE_FRONT - ENGINE_HALF, out + side * ENGINE_HALF);
            half.lineTo(ENGINE_BACK + ENGINE_HALF, out + side * ENGINE_HALF);
            half.lineTo(ENGINE_BACK, out);
            half.closePath();
            halves[(side + 1) / 2] = half;
        }
        return halves;
    }

    /** One half of a part, on the side {@code side} gives: 1 to the right of the spine, -1 to its left. */
    private static Shape half(double[][] outline, int side) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(outline[0][0], 0);
        for (double[] corner : outline) {
            path.lineTo(corner[0], corner[1] * side);
        }
        path.lineTo(outline[outline.length - 1][0], 0);
        path.closePath();
        return path;
    }

    private static Shape whole(double[][] outline) {
        Area area = new Area(half(outline, 1));
        area.add(new Area(half(outline, -1)));
        return new Path2D.Double(area);
    }

    /** The whole plane as one outline, so its veil is laid once where its parts overlap. */
    private static Shape shadow() {
        Area area = new Area(whole(BODY_HALF));
        area.add(new Area(WINGS));
        area.add(new Area(TAIL));
        for (int side = -1; side <= 1; side += 2) {
            area.add(new Area(new Rectangle2D.Double(ENGINE_BACK, side * ENGINE_OUT - ENGINE_HALF, ENGINE_FRONT - ENGINE_BACK,
                    2 * ENGINE_HALF)));
        }
        return new Path2D.Double(area);
    }
}
