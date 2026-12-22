package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.KeptPictures;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.ThrownLightDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.HashMap;
import java.util.Map;

/**
 * The Beacon's light where Lightfall threw it, in the Beacon's own lamplight: a shaft from the lantern as it is thrown,
 * a pool that opens to its reach and brightens as it lands, then stands calm under a hairline rim, along which a brighter
 * arc runs down the time it has left; as its time ends it dims and draws in.
 */
final class LightfallArt {

    /** The shaft from the lantern shows over this first share of the landing, this wide in cells, this strong. */
    private static final float THROW_SHARE = 0.4f;
    private static final float THROW_WIDE = 0.16f;
    private static final float THROW_ALPHA = 0.5f;
    /** The pool opens over this share of the landing, in this many kept steps. */
    private static final float OPEN_SHARE = 0.45f;
    private static final int OPEN_STEPS = 24;
    /** The pool at full strength: faint in its middle, brighter toward its edge. */
    private static final float[] POOL_STOPS = {0f, 0.72f, 1f};
    private static final float[] POOL_ALPHA = {0.08f, 0.06f, 0.16f};
    /** How strong the pool stands, and how much more it shows as it lands. */
    private static final float STANDING = 0.7f;
    private static final float LANDING = 0.3f;
    /** Going out, it draws in by this share of its reach, in this many kept steps. */
    private static final float DRAWS_IN = 0.12f;
    private static final int OUT_STEPS = 16;
    /** The rim in the Beacon's soft layers round the pool: each one's width in cells, then how strong it is. */
    private static final float[] RIM_WIDE = {0.27f, 0.13f, 0.045f};
    private static final float[] RIM_ALPHA = {0.04f, 0.07f, 0.2f};
    /** The arc of time left over the rim: its width in cells, and how strong it and its halo are. */
    private static final float TIME_WIDE = 0.05f;
    private static final float TIME_HALO_WIDE = 0.16f;
    private static final float TIME_ALPHA = 0.55f;
    private static final float TIME_HALO_ALPHA = 0.1f;
    /** The arc's colour at each opacity it can take, so a frame makes none. */
    private static final Color[] TIME_TONES = tones(EffectLooks.color(EffectLook.LIGHT_HIGH));
    /** The arc's halo and line, by the scale they were made for. */
    private static final KeptPictures.Part<Map<Integer, Stroke[]>> TIME_STROKES = KeptPictures.Part.of(_ -> new HashMap<>());

    /** A kept pool: its full reach, the step it has opened to and the step it has drawn in to. */
    private record PoolLook(float radius, int opened, int drawnIn) {
    }

    private LightfallArt() {
    }

    static void paint(Graphics2D g2, ThrownLightDraw light, int scale) {
        Color warm = EffectLooks.color(EffectLook.LIGHT);
        Color high = EffectLooks.color(EffectLook.LIGHT_HIGH);
        float landed = light.landed();
        Object hint = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (landed < THROW_SHARE) {
            float shaft = THROW_ALPHA * (1f - landed / THROW_SHARE);
            g2.setColor(ColorAlpha.withAlpha(high, Math.round(255 * shaft)));
            g2.fill(FlatShapes.sliver(light.lanternX(), light.lanternY(), light.x(), light.y(), THROW_WIDE * scale));
        }
        int opened = Math.max(1, (int) Math.ceil(Easing.out(landed / OPEN_SHARE) * OPEN_STEPS));
        int drawnIn = (int) Math.ceil(light.out() * OUT_STEPS);
        float radius = light.radius() * opened / OPEN_STEPS * (1f - DRAWS_IN * drawnIn / OUT_STEPS);
        float strength = (float) ((STANDING + LANDING * (1 - Easing.out(landed))) * (1 - Easing.inOut(light.out())));
        if (strength > 0f && radius >= 1f) {
            Composite composite = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, strength)));
            Stamps.paint(g2, new PoolLook(light.radius(), opened, drawnIn), light.x(), light.y(),
                    radius + RIM_WIDE[0] * scale, g -> {
                Color[] stops = new Color[POOL_STOPS.length];
                for (int i = 0; i < stops.length; i++) {
                    stops[i] = alpha(i == 0 ? high : warm, POOL_ALPHA[i]);
                }
                g.setPaint(new RadialGradientPaint(new Point2D.Float(0f, 0f), radius, POOL_STOPS, stops));
                g.fill(new Ellipse2D.Float(-radius, -radius, 2 * radius, 2 * radius));
                for (int pass = 0; pass < RIM_WIDE.length; pass++) {
                    g.setStroke(new BasicStroke(RIM_WIDE[pass] * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.setColor(alpha(warm, RIM_ALPHA[pass]));
                    g.draw(new Ellipse2D.Float(-radius, -radius, 2 * radius, 2 * radius));
                }
            });
            g2.setComposite(composite);
            timeLeft(g2, light, radius, scale, strength);
        }
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, hint);
    }

    /** The arc of the time left, from the top of the rim round with the clock, over a faint halo of its colour. */
    private static void timeLeft(Graphics2D g2, ThrownLightDraw light, float radius, int scale, float strength) {
        double extent = -360.0 * light.left();
        if (extent > -0.5) {
            return;
        }
        Stroke stroke = g2.getStroke();
        Arc2D.Float arc = new Arc2D.Float(light.x() - radius, light.y() - radius, 2 * radius, 2 * radius, 90f,
                (float) extent, Arc2D.OPEN);
        Stroke[] strokes = KeptPictures.current().part(TIME_STROKES).computeIfAbsent(scale, LightfallArt::timeStrokes);
        g2.setStroke(strokes[0]);
        g2.setColor(TIME_TONES[opacity(TIME_HALO_ALPHA * strength)]);
        g2.draw(arc);
        g2.setStroke(strokes[1]);
        g2.setColor(TIME_TONES[opacity(TIME_ALPHA * strength)]);
        g2.draw(arc);
        g2.setStroke(stroke);
    }

    /** The time arc's halo and line on a board of {@code scale}. */
    private static Stroke[] timeStrokes(int scale) {
        return new Stroke[] {new BasicStroke(TIME_HALO_WIDE * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND),
                new BasicStroke(TIME_WIDE * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)};
    }

    private static Color[] tones(Color base) {
        Color[] tones = new Color[256];
        for (int a = 0; a < tones.length; a++) {
            tones[a] = new Color(base.getRed(), base.getGreen(), base.getBlue(), a);
        }
        return tones;
    }

    private static int opacity(float share) {
        return Math.round(Math.clamp(share, 0f, 1f) * 255);
    }

    private static Color alpha(Color base, float opacity) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), opacity(opacity));
    }
}
