package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.render.BeamDraw;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;

/**
 * A Beacon's beams of held light, flat and see-through, an outer cone over a brighter core: its Spotlight's onto the
 * enemy it holds, and its Watchman's onto the tower it watches, fading as it nears it
 * so that the tower stays clear.
 */
final class BeaconBeamArt {

    /** A cone's half-widths at the lantern and at its end, in its stroke's width, and its core's share of them. */
    private record Cone(float near, float far, float core) {
    }

    private static final Cone SPOTLIGHT = new Cone(0.14f, 0.7f, 0.45f);
    private static final Cone WATCH = new Cone(0.12f, 0.5f, 0.4f);
    private static final float CONE_ALPHA = 0.18f;
    private static final float CORE_ALPHA = 0.32f;
    /** How much stronger the Watchman's band is than a cone, and how much of that it keeps where it meets its tower. */
    private static final float WATCH_STRENGTH = 1.5f;
    private static final float WATCH_END = 0.45f;

    private BeaconBeamArt() {
    }

    static void paintSpotlight(Graphics2D g2, BeamDraw beam, Color color) {
        float length = lengthOf(beam);
        if (length >= 1f) {
            cone(g2, beam, -(beam.toY() - beam.fromY()) / length, (beam.toX() - beam.fromX()) / length, opaque(color));
        }
    }

    static void paintWatch(Graphics2D g2, BeamDraw beam, Color color) {
        float length = lengthOf(beam);
        if (length >= 1f) {
            watch(g2, beam, -(beam.toY() - beam.fromY()) / length, (beam.toX() - beam.fromX()) / length,
                    beam.strokeWidth(), opaque(color));
        }
    }

    private static float lengthOf(BeamDraw beam) {
        return (float) Math.hypot(beam.toX() - beam.fromX(), beam.toY() - beam.fromY());
    }

    private static Color opaque(Color color) {
        return new Color(color.getRGB() & 0xffffff);
    }

    /** A cone of light from the lantern to its end, its core brighter, in two flat tones. */
    private static void cone(Graphics2D g2, BeamDraw beam, float nx, float ny, Color colour) {
        float near = beam.strokeWidth() * SPOTLIGHT.near();
        float far = beam.strokeWidth() * SPOTLIGHT.far();
        g2.setColor(ColorAlpha.scaleAlpha(colour, CONE_ALPHA));
        g2.fill(TowerStrokePainter.band(beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny, near, far));
        g2.setColor(ColorAlpha.scaleAlpha(colour, CORE_ALPHA));
        g2.fill(TowerStrokePainter.band(beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny,
                near * SPOTLIGHT.core(), far * SPOTLIGHT.core()));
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
