package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.render.BeamDraw;
import td.ui.render.EffectLook;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.EnumMap;
import java.util.Map;

/**
 * A Beacon's beams of held light, flat and see-through, an outer cone over a brighter core: its Spotlight's onto the
 * enemy it holds, in the shape of the pick's lamp, and its Watchman's onto the tower it watches, fading as it nears it
 * so that the tower stays clear.
 */
final class BeaconBeamArt {

    /** The shape of a beam of each look: a cone, broad or narrow, a narrow one between two short rays, or a band. */
    private enum Shape {
        BROAD,
        NARROW,
        FAN,
        WATCH
    }

    private static final Map<EffectLook, Shape> SHAPES = new EnumMap<>(Map.of(EffectLook.SPOTLIGHT, Shape.BROAD,
            EffectLook.SPOTLIGHT_EMBER, Shape.NARROW, EffectLook.SPOTLIGHT_GOLD, Shape.FAN, EffectLook.WATCH_BEAM,
            Shape.WATCH));

    /** A cone's half-widths at the lantern and at its end, in its stroke's width, and its core's share of them. */
    private record Cone(float near, float far, float core) {
    }

    private static final Cone BROAD = new Cone(0.14f, 0.7f, 0.45f);
    private static final Cone NARROW = new Cone(0.06f, 0.3f, 0.5f);
    private static final Cone WATCH = new Cone(0.12f, 0.5f, 0.4f);
    /** The Ringleader's rays beside its cone, closing on the enemy: how far to its side they end, and how wide. */
    private static final float SIDE_RAY_OUT = 0.55f;
    private static final float SIDE_RAY_FAR = 0.1f;
    private static final float CONE_ALPHA = 0.18f;
    private static final float CORE_ALPHA = 0.32f;
    /** How much stronger the Watchman's band is than a cone, and how much of that it keeps where it meets its tower. */
    private static final float WATCH_STRENGTH = 1.5f;
    private static final float WATCH_END = 0.45f;

    private BeaconBeamArt() {
    }

    static void paint(Graphics2D g2, BeamDraw beam, Color color) {
        float dx = beam.toX() - beam.fromX();
        float dy = beam.toY() - beam.fromY();
        float length = (float) Math.hypot(dx, dy);
        if (length < 1f) {
            return;
        }
        float nx = -dy / length;
        float ny = dx / length;
        float w = beam.strokeWidth();
        Color opaque = new Color(color.getRGB() & 0xffffff);
        switch (SHAPES.getOrDefault(beam.look(), Shape.BROAD)) {
            case WATCH -> watch(g2, beam, nx, ny, w, opaque);
            case NARROW -> cone(g2, beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny, w, NARROW, opaque);
            case FAN -> {
                cone(g2, beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny, w, NARROW, opaque);
                for (int side = -1; side <= 1; side += 2) {
                    float endX = beam.toX() + nx * side * w * SIDE_RAY_OUT;
                    float endY = beam.toY() + ny * side * w * SIDE_RAY_OUT;
                    g2.setColor(ColorAlpha.scaleAlpha(opaque, CORE_ALPHA));
                    g2.fill(TowerStrokePainter.band(beam.fromX(), beam.fromY(), endX, endY, nx, ny, 0f, w * SIDE_RAY_FAR));
                }
            }
            case BROAD -> cone(g2, beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny, w, BROAD, opaque);
        }
    }

    /** A cone of light from the lantern to its end, its core brighter, in two flat tones. */
    private static void cone(Graphics2D g2, float x0, float y0, float x1, float y1, float nx, float ny, float w,
            Cone cone, Color colour) {
        g2.setColor(ColorAlpha.scaleAlpha(colour, CONE_ALPHA));
        g2.fill(TowerStrokePainter.band(x0, y0, x1, y1, nx, ny, w * cone.near(), w * cone.far()));
        g2.setColor(ColorAlpha.scaleAlpha(colour, CORE_ALPHA));
        g2.fill(TowerStrokePainter.band(x0, y0, x1, y1, nx, ny, w * cone.near() * cone.core(),
                w * cone.far() * cone.core()));
    }

    /** The Watchman's band: a cone that fades from the lantern to the tower it watches. */
    private static void watch(Graphics2D g2, BeamDraw beam, float nx, float ny, float w, Color colour) {
        float cone = CONE_ALPHA * WATCH_STRENGTH;
        float core = CORE_ALPHA * WATCH_STRENGTH;
        g2.setPaint(new GradientPaint(beam.fromX(), beam.fromY(), ColorAlpha.scaleAlpha(colour, cone), beam.toX(),
                beam.toY(), ColorAlpha.scaleAlpha(colour, cone * WATCH_END)));
        g2.fill(TowerStrokePainter.band(beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny, w * WATCH.near(),
                w * WATCH.far()));
        g2.setPaint(new GradientPaint(beam.fromX(), beam.fromY(), ColorAlpha.scaleAlpha(colour, core), beam.toX(),
                beam.toY(), ColorAlpha.scaleAlpha(colour, core * WATCH_END)));
        g2.fill(TowerStrokePainter.band(beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny,
                w * WATCH.near() * WATCH.core(), w * WATCH.far() * WATCH.core()));
    }
}
