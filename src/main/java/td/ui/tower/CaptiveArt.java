package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.render.CaptiveDraw;
import td.ui.render.EffectLook;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * A captive broken loose, flat and faceted as it is under the gun, its eyes lit as they were before it broke free: the
 * Daemon's horned head riding its prey on a tongue of Soulfire, the Yeti's furred head roaring over the ground its storm
 * reaches, the Dragon flying with its wings spread over the swath it burns, as wide as it burns; or a tongue of Soulfire
 * passing on.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CaptiveArt {

    private static final float GROUND_ALPHA = 0.16f;
    private static final float RIM_ALPHA = 0.55f;
    private static final float RIM_CELLS = 0.04f;
    /** A head's size as it starts, in cells. */
    private static final float HEAD_CELLS = 0.36f;
    /** How far over its spot a head's chin rides, in cells, however big it is: what it is on stays in sight. */
    private static final float CHIN_CELLS = 0.15f;
    /** A dragon's length and half its wingspan, in cells. */
    private static final float DRAGON_CELLS = 1.1f;
    private static final float WING_CELLS = 0.8f;
    /**
     * The swath burning behind a dragon: so long in cells, its edges ragged in so many tongues, as narrow at its end as
     * this share of where it starts; its outer fire and its hotter middle, so far out of the whole width, this opaque.
     */
    private static final float SWATH_CELLS = 1.8f;
    private static final int SWATH_TONGUES = 4;
    private static final float SWATH_END = 0.35f;
    private static final float TONGUE_DEPTH = 0.4f;
    private static final float SWATH_MIDDLE = 0.55f;
    private static final float SWATH_ALPHA = 0.2f;
    private static final float MIDDLE_ALPHA = 0.25f;
    /** A leaping tongue of Soulfire's head, in cells; its tail is this many heads long. */
    private static final float FLAME_HEAD_CELLS = 0.13f;
    private static final float FLAME_TAIL_HEADS = 3.2f;
    /** How much darker a face turned from the light is. */
    private static final double SHADE = 0.3;

    private static final float[] DAEMON_HEAD = {0, -0.9f, 0.62f, -0.62f, 0.8f, 0, 0.5f, 0.62f, 0, 0.82f, -0.5f, 0.62f,
        -0.8f, 0, -0.62f, -0.62f};
    private static final float[] DAEMON_JAW = {-0.8f, 0, 0.8f, 0, 0.5f, 0.62f, 0, 0.82f, -0.5f, 0.62f};
    private static final float[] DAEMON_HORN = {-0.55f, -0.55f, -1.0f, -0.95f, -0.85f, -1.55f, -0.72f, -1.0f,
        -0.28f, -0.78f};
    private static final float[] DAEMON_EYE = {-0.64f, -0.08f, -0.4f, -0.26f, -0.16f, -0.08f, -0.4f, 0.1f};
    private static final float[] DAEMON_PUPIL = {-0.46f, -0.08f, -0.4f, -0.17f, -0.34f, -0.08f, -0.4f, 0.01f};
    private static final float[] SOUL_TONGUES = {-0.55f, 0.45f, -0.3f, 1.25f, -0.08f, 0.9f, 0.12f, 1.35f, 0.3f, 0.95f,
        0.55f, 0.45f};

    /** A yeti's head: its fur ends in so many tufts, cut in so deep between them. */
    private static final int YETI_TUFTS = 11;
    private static final float TUFT_CUT = 0.8f;
    private static final float[] YETI_HEAD = tufted(YETI_TUFTS, 1f, TUFT_CUT);
    private static final float[] YETI_SHADE = tufted(YETI_TUFTS, 0.78f, 0.78f * TUFT_CUT);
    private static final float[] YETI_FACE = {-0.55f, -0.38f, 0.55f, -0.38f, 0.62f, 0.25f, 0.32f, 0.62f, -0.32f, 0.62f,
        -0.62f, 0.25f};
    private static final float[] YETI_EYE = {-0.4f, -0.12f, -0.27f, -0.24f, -0.14f, -0.12f, -0.27f, 0};
    private static final float[] YETI_MOUTH = {-0.26f, 0.18f, 0.26f, 0.18f, 0.18f, 0.5f, -0.18f, 0.5f};
    private static final float[] YETI_FANG = {-0.22f, 0.18f, -0.12f, 0.18f, -0.17f, 0.36f};
    /** A yeti's squat body under its head, as on its stand: belted, its arms down to its fists, short legs. */
    private static final float[] YETI_TORSO = {-1.0f, 0.45f, 1.0f, 0.45f, 1.15f, 1.2f, 0.85f, 1.85f, -0.85f, 1.85f,
        -1.15f, 1.2f};
    private static final float[] YETI_TORSO_SHADE = {0.2f, 0.45f, 1.0f, 0.45f, 1.15f, 1.2f, 0.85f, 1.85f, 0.25f, 1.85f};
    private static final float[] YETI_BELT = {-1.12f, 1.3f, 1.12f, 1.3f, 1.06f, 1.5f, -1.06f, 1.5f};
    private static final float[] YETI_ARM = {-0.95f, 0.5f, -1.55f, 0.95f, -1.62f, 1.6f, -1.28f, 1.62f, -1.22f, 1.1f,
        -0.9f, 0.95f};
    private static final float[] YETI_FIST = {-1.72f, 1.52f, -1.3f, 1.48f, -1.18f, 1.78f, -1.38f, 2.0f, -1.7f, 1.95f};
    private static final float[] YETI_LEG = {-0.78f, 1.75f, -0.25f, 1.75f, -0.3f, 2.2f, -0.82f, 2.2f};

    private static final float[] DRAGON_WING = {0.12f, 0.06f, 0.02f, 1.0f, -0.18f, 0.92f, -0.22f, 0.62f, -0.4f, 0.55f,
        -0.3f, 0.1f};
    private static final float[] DRAGON_WING_EDGE = {0.12f, 0.06f, 0.02f, 1.0f, -0.05f, 0.96f, 0.04f, 0.06f};
    private static final float[] DRAGON_TAIL = {-0.3f, -0.05f, -0.95f, 0, -0.3f, 0.05f};
    private static final float[] DRAGON_BARB = {-0.9f, 0, -1.05f, -0.08f, -1.12f, 0, -1.05f, 0.08f};
    private static final float[] DRAGON_BODY = {0.32f, 0, 0.15f, -0.12f, -0.28f, -0.09f, -0.42f, 0, -0.28f, 0.09f,
        0.15f, 0.12f};
    private static final float[] DRAGON_SKULL = {0.62f, 0, 0.47f, -0.08f, 0.3f, -0.07f, 0.3f, 0.07f, 0.47f, 0.08f};
    private static final float[] DRAGON_HORN = {0.36f, -0.06f, 0.18f, -0.16f, 0.3f, -0.03f};
    private static final float[] DRAGON_SPIKE = {0.05f, 0, -0.03f, -0.04f, -0.03f, 0.04f};
    /** Spikes down a dragon's back: so many, the first so far ahead of its middle and each so far behind the last. */
    private static final int DRAGON_SPIKES = 3;
    private static final float SPIKE_FIRST = 0.08f;
    private static final float SPIKE_APART = 0.12f;

    private CaptiveArt() {
    }

    static void paint(Graphics2D g2, CaptiveDraw captive) {
        switch (captive.creature()) {
            case DAEMON_HEAD -> daemon(g2, captive);
            case YETI -> {
                if (captive.reach() > 0f) {
                    storm(g2, captive, EffectLooks.color(EffectLook.COLD_BREATH));
                }
                if (captive.size() > 0f) {
                    yeti(g2, captive);
                }
            }
            case YETI_BODY -> yetiBody(g2, captive);
            case DRAGON -> dragon(g2, captive);
            case SOUL_FLAME -> soulFlame(g2, captive);
        }
    }

    /** The ground its storm reaches. */
    private static void storm(Graphics2D g2, CaptiveDraw captive, Color tone) {
        Ellipse2D ground = new Ellipse2D.Float(captive.x() - captive.reach(), captive.y() - captive.reach(),
                captive.reach() * 2, captive.reach() * 2);
        g2.setColor(faded(tone, GROUND_ALPHA * captive.alpha()));
        g2.fill(ground);
        g2.setStroke(new BasicStroke(Math.max(1f, RIM_CELLS * captive.unit())));
        g2.setColor(faded(tone, RIM_ALPHA * captive.alpha()));
        g2.draw(ground);
    }

    /** The Daemon's head over its prey as it is under the gun: horns swept up, lit eyes, Soulfire licking down from it. */
    private static void daemon(Graphics2D g2, CaptiveDraw captive) {
        float alpha = captive.alpha();
        float r = HEAD_CELLS * captive.size() * captive.unit();
        AffineTransform before = g2.getTransform();
        g2.translate(captive.x(), captive.y() - CHIN_CELLS * captive.unit() - r * 0.9f);
        g2.scale(r, r);
        fill(g2, SOUL_TONGUES, EffectLooks.color(EffectLook.SOUL_FIRE), alpha);
        pair(g2, DAEMON_HORN, ScorcherBodies.HORN, BeingPainter.mix(ScorcherBodies.HORN, Color.BLACK, SHADE), alpha);
        fill(g2, DAEMON_HEAD, ScorcherBodies.DAEMON_SKIN, alpha);
        fill(g2, DAEMON_JAW, BeingPainter.mix(ScorcherBodies.DAEMON_SKIN, Color.BLACK, SHADE), alpha);
        Color lit = ScorcherWorks.EYES_LIT.get(ScorcherBodies.Kind.DAEMON);
        pair(g2, DAEMON_EYE, lit, lit, alpha);
        pair(g2, DAEMON_PUPIL, ScorcherBodies.PUPIL, ScorcherBodies.PUPIL, alpha);
        g2.setTransform(before);
    }

    /** The Yeti's head roaring in its storm: its fur in tufts, darker at their tips, its dark blue face with lit eyes and an open mouth with two fangs. */
    private static void yeti(Graphics2D g2, CaptiveDraw captive) {
        float alpha = captive.alpha();
        float r = HEAD_CELLS * captive.size() * captive.unit();
        AffineTransform before = g2.getTransform();
        g2.translate(captive.x(), captive.y() - CHIN_CELLS * captive.unit() - r * 0.9f);
        g2.scale(r, r);
        fill(g2, YETI_HEAD, BeingPainter.mix(ScorcherCaptives.FUR, Color.BLACK, SHADE * 0.5), alpha);
        fill(g2, YETI_SHADE, ScorcherCaptives.FUR, alpha);
        fill(g2, YETI_FACE, ScorcherCaptives.YETI_FACE, alpha);
        Color lit = ScorcherWorks.EYES_LIT.get(ScorcherBodies.Kind.YETI);
        pair(g2, YETI_EYE, lit, lit, alpha);
        fill(g2, YETI_MOUTH, ScorcherBodies.PUPIL, alpha);
        pair(g2, YETI_FANG, ScorcherBodies.HORN, ScorcherBodies.HORN, alpha);
        g2.setTransform(before);
    }

    /** The Yeti's body under its head, grown out from under it by the draw's alpha: it stays opaque, as the stand's does. */
    private static void yetiBody(Graphics2D g2, CaptiveDraw captive) {
        float grown = captive.alpha();
        float r = HEAD_CELLS * captive.size() * captive.unit();
        if (grown <= 0f || r <= 0f) {
            return;
        }
        AffineTransform before = g2.getTransform();
        g2.translate(captive.x(), captive.y() - CHIN_CELLS * captive.unit() - r * 0.9f);
        g2.scale(r * (0.5f + 0.5f * grown), r * grown);
        Color shade = BeingPainter.mix(ScorcherCaptives.FUR, Color.BLACK, SHADE * 0.5);
        pair(g2, YETI_LEG, shade, shade, 1f);
        pair(g2, YETI_ARM, shade, BeingPainter.mix(ScorcherCaptives.FUR, Color.BLACK, SHADE), 1f);
        fill(g2, YETI_TORSO, ScorcherCaptives.FUR, 1f);
        fill(g2, YETI_TORSO_SHADE, shade, 1f);
        fill(g2, YETI_BELT, ScorcherBodies.LEATHER, 1f);
        pair(g2, YETI_FIST, ScorcherCaptives.MITT, BeingPainter.mix(ScorcherCaptives.MITT, Color.BLACK, SHADE), 1f);
        g2.setTransform(before);
    }

    /**
     * The Dragon along its heading, seen from above: behind it the swath it burns, as wide as it burns and fading in
     * steps, then its spread wings, tail, body, spikes and horned head.
     */
    private static void dragon(Graphics2D g2, CaptiveDraw captive) {
        float alpha = captive.alpha();
        float length = DRAGON_CELLS * captive.size() * captive.unit();
        AffineTransform before = g2.getTransform();
        g2.translate(captive.x(), captive.y());
        g2.rotate(captive.heading());
        if (captive.reach() > 0f) {
            float swath = SWATH_CELLS * captive.unit();
            g2.setColor(faded(EffectLooks.color(EffectLook.DRAGON_FIRE), SWATH_ALPHA * alpha));
            g2.fill(swath(swath, captive.reach()));
            g2.setColor(faded(EffectLooks.color(EffectLook.DRAGON_FIRE), MIDDLE_ALPHA * alpha));
            g2.fill(swath(swath * SWATH_MIDDLE, captive.reach() * SWATH_MIDDLE));
        }
        if (captive.size() <= 0f) {
            g2.setTransform(before);
            return;
        }
        AffineTransform flying = g2.getTransform();
        g2.scale(length, WING_CELLS * captive.size() * captive.unit());
        sides(g2, DRAGON_WING, ScorcherCaptives.DRAGON_DARK, alpha);
        sides(g2, DRAGON_WING_EDGE, ScorcherCaptives.DRAGON, alpha);
        g2.setTransform(flying);
        g2.scale(length, length);
        fill(g2, DRAGON_TAIL, ScorcherCaptives.DRAGON, alpha);
        fill(g2, DRAGON_BARB, ScorcherCaptives.DRAGON_DARK, alpha);
        fill(g2, DRAGON_BODY, ScorcherCaptives.DRAGON, alpha);
        for (int i = 0; i < DRAGON_SPIKES; i++) {
            g2.translate(SPIKE_FIRST - i * SPIKE_APART, 0);
            fill(g2, DRAGON_SPIKE, ScorcherBodies.HORN, alpha);
            g2.translate(-(SPIKE_FIRST - i * SPIKE_APART), 0);
        }
        sides(g2, DRAGON_HORN, ScorcherBodies.HORN, alpha);
        fill(g2, DRAGON_SKULL, ScorcherCaptives.DRAGON, alpha);
        g2.setTransform(before);
    }

    /**
     * The fire behind a dragon flying along +x: {@code half} each side where it is, narrowing over {@code length} behind,
     * its two edges ragged in tongues that lick back.
     */
    private static Path2D.Float swath(float length, float half) {
        Path2D.Float shape = new Path2D.Float();
        shape.moveTo(0, -half);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= SWATH_TONGUES; i++) {
                int k = side < 0 ? i : SWATH_TONGUES + 1 - i;
                float x = -length * k / SWATH_TONGUES;
                float wide = half * (1 - (1 - SWATH_END) * k / SWATH_TONGUES);
                float back = length / SWATH_TONGUES;
                float notch = x + back * 0.5f;
                float cut = side * wide * (1 - TONGUE_DEPTH);
                // Behind each notch the tongue's tip: met after it along the top, which runs back, and before it along
                // the bottom, which runs forward.
                if (side < 0) {
                    shape.lineTo(notch, cut);
                    shape.lineTo(x, side * wide);
                } else {
                    shape.lineTo(x, side * wide);
                    shape.lineTo(notch, cut);
                }
            }
            if (side < 0) {
                shape.lineTo(-length, 0);
            }
        }
        shape.lineTo(0, half);
        shape.closePath();
        return shape;
    }

    /** The points, x and y in turn, round a head {@code out} wide whose rim dips to {@code in} between {@code tufts}. */
    private static float[] tufted(int tufts, float out, float in) {
        float[] points = new float[tufts * 4];
        for (int k = 0; k < tufts * 2; k++) {
            double angle = -Math.PI / 2 + k * Math.PI / tufts;
            float r = k % 2 == 0 ? out : in;
            points[k * 2] = (float) Math.cos(angle) * r;
            points[k * 2 + 1] = (float) Math.sin(angle) * r;
        }
        return points;
    }

    /** A tongue of Soulfire along its heading: a faceted head with a point drawn out behind it, its core paler. */
    private static void soulFlame(Graphics2D g2, CaptiveDraw flame) {
        float r = FLAME_HEAD_CELLS * flame.unit() * flame.size();
        float tail = r * FLAME_TAIL_HEADS;
        AffineTransform before = g2.getTransform();
        g2.translate(flame.x(), flame.y());
        g2.rotate(flame.heading());
        g2.setColor(faded(EffectLooks.color(EffectLook.SOUL_FIRE), flame.alpha()));
        g2.fill(tongue(r, tail));
        g2.setColor(faded(EffectLooks.color(EffectLook.SOUL_FIRE_CORE), flame.alpha()));
        g2.fill(tongue(r * 0.55f, tail * 0.45f));
        g2.setTransform(before);
    }

    /** A tongue along +x: a faceted head of radius {@code r} with a point {@code tail} behind it. */
    private static Path2D.Float tongue(float r, float tail) {
        Path2D.Float shape = new Path2D.Float();
        shape.moveTo(r, 0);
        shape.lineTo(r * 0.5f, -r * 0.87f);
        shape.lineTo(-r * 0.5f, -r * 0.87f);
        shape.lineTo(-r - tail, 0);
        shape.lineTo(-r * 0.5f, r * 0.87f);
        shape.lineTo(r * 0.5f, r * 0.87f);
        shape.closePath();
        return shape;
    }

    /** The polygon of {@code points}, x and y in turn, in {@code color} at {@code alpha}. */
    private static void fill(Graphics2D g2, float[] points, Color color, float alpha) {
        Path2D.Float shape = new Path2D.Float();
        shape.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            shape.lineTo(points[i], points[i + 1]);
        }
        shape.closePath();
        g2.setColor(faded(color, alpha));
        g2.fill(shape);
    }

    /** {@link #fill} and its mirror across the up axis, as a pair of horns or eyes: the far one in {@code far}. */
    private static void pair(Graphics2D g2, float[] points, Color near, Color far, float alpha) {
        fill(g2, points, near, alpha);
        AffineTransform before = g2.getTransform();
        g2.scale(-1, 1);
        fill(g2, points, far, alpha);
        g2.setTransform(before);
    }

    /** {@link #fill} and its mirror across the heading, as a dragon's two wings. */
    private static void sides(Graphics2D g2, float[] points, Color color, float alpha) {
        fill(g2, points, color, alpha);
        AffineTransform before = g2.getTransform();
        g2.scale(1, -1);
        fill(g2, points, color, alpha);
        g2.setTransform(before);
    }

    private static Color faded(Color color, float alpha) {
        return ColorAlpha.withAlpha(color, Math.round(255 * Math.clamp(alpha, 0f, 1f)));
    }
}
