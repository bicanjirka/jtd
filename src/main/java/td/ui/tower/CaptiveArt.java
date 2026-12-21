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
import java.awt.geom.Rectangle2D;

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
    /** The swath behind a dragon: so many steps, each so long in cells, each fainter than the last from this. */
    private static final int SWATH_STEPS = 3;
    private static final float SWATH_STEP_CELLS = 0.6f;
    private static final float SWATH_ALPHA = 0.2f;
    /** A leaping tongue of Soulfire's head, in cells; its tail is this many heads long. */
    private static final float FLAME_HEAD_CELLS = 0.09f;
    private static final float FLAME_TAIL_HEADS = 3.2f;
    /** How much darker a face turned from the light is. */
    private static final double SHADE = 0.3;

    private static final float[] DAEMON_HEAD = {0, -0.9f, 0.62f, -0.62f, 0.8f, 0, 0.5f, 0.62f, 0, 0.82f, -0.5f, 0.62f,
        -0.8f, 0, -0.62f, -0.62f};
    private static final float[] DAEMON_JAW = {-0.8f, 0, 0.8f, 0, 0.5f, 0.62f, 0, 0.82f, -0.5f, 0.62f};
    private static final float[] DAEMON_BROW = {-0.78f, -0.3f, 0.78f, -0.3f, 0.7f, -0.12f, 0, -0.02f, -0.7f, -0.12f};
    private static final float[] DAEMON_HORN = {-0.55f, -0.55f, -1.0f, -0.95f, -0.85f, -1.55f, -0.72f, -1.0f,
        -0.28f, -0.78f};
    private static final float[] DAEMON_EYE = {-0.58f, -0.12f, -0.14f, 0.02f, -0.5f, 0.16f};
    private static final float[] DAEMON_MOUTH = {-0.32f, 0.36f, 0.32f, 0.36f, 0.2f, 0.52f, -0.2f, 0.52f};
    private static final float[] FANG = {-0.28f, 0.36f, -0.16f, 0.36f, -0.22f, 0.56f};
    private static final float[] SOUL_TONGUES = {-0.55f, 0.45f, -0.3f, 1.25f, -0.08f, 0.9f, 0.12f, 1.35f, 0.3f, 0.95f,
        0.55f, 0.45f};

    private static final float[] YETI_HEAD = {0, -1.0f, 0.38f, -0.82f, 0.78f, -0.78f, 0.98f, -0.1f, 0.78f, 0.62f, 0, 0.92f,
        -0.78f, 0.62f, -0.98f, -0.1f, -0.78f, -0.78f, -0.38f, -0.82f};
    private static final float[] YETI_SHADE = {0.98f, -0.1f, 0.78f, 0.62f, 0, 0.92f, 0.1f, 0.6f, 0.62f, 0.3f};
    private static final float[] YETI_FACE = {-0.55f, -0.38f, 0.55f, -0.38f, 0.62f, 0.25f, 0.32f, 0.62f, -0.32f, 0.62f,
        -0.62f, 0.25f};
    private static final float[] YETI_EYE = {-0.4f, -0.12f, -0.27f, -0.24f, -0.14f, -0.12f, -0.27f, 0};
    private static final float[] YETI_MOUTH = {-0.26f, 0.18f, 0.26f, 0.18f, 0.18f, 0.5f, -0.18f, 0.5f};
    private static final float[] YETI_FANG = {-0.22f, 0.18f, -0.12f, 0.18f, -0.17f, 0.36f};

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
                storm(g2, captive, EffectLooks.color(EffectLook.COLD_BREATH));
                yeti(g2, captive);
            }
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

    /** The Daemon's head over its prey: horns swept up, a dark brow over lit slits, fangs, Soulfire licking down from it. */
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
        fill(g2, DAEMON_BROW, ScorcherBodies.DAEMON_WING, alpha);
        Color lit = ScorcherWorks.EYES_LIT.get(ScorcherBodies.Kind.DAEMON);
        pair(g2, DAEMON_EYE, lit, lit, alpha);
        fill(g2, DAEMON_MOUTH, ScorcherBodies.PUPIL, alpha);
        pair(g2, FANG, ScorcherBodies.HORN, ScorcherBodies.HORN, alpha);
        g2.setTransform(before);
    }

    /** The Yeti's head roaring in its storm: furred, its dark blue face with lit eyes and an open mouth with two fangs. */
    private static void yeti(Graphics2D g2, CaptiveDraw captive) {
        float alpha = captive.alpha();
        float r = HEAD_CELLS * captive.size() * captive.unit();
        AffineTransform before = g2.getTransform();
        g2.translate(captive.x(), captive.y() - CHIN_CELLS * captive.unit() - r * 0.9f);
        g2.scale(r, r);
        fill(g2, YETI_HEAD, ScorcherCaptives.FUR, alpha);
        fill(g2, YETI_SHADE, BeingPainter.mix(ScorcherCaptives.FUR, Color.BLACK, SHADE * 0.6), alpha);
        fill(g2, YETI_FACE, ScorcherCaptives.YETI_FACE, alpha);
        Color lit = ScorcherWorks.EYES_LIT.get(ScorcherBodies.Kind.YETI);
        pair(g2, YETI_EYE, lit, lit, alpha);
        fill(g2, YETI_MOUTH, ScorcherBodies.PUPIL, alpha);
        pair(g2, YETI_FANG, ScorcherBodies.HORN, ScorcherBodies.HORN, alpha);
        g2.setTransform(before);
    }

    /**
     * The Dragon along its heading, seen from above: behind it the swath it burns, as wide as it burns and fading in
     * steps, then its spread wings, tail, body, spikes and horned head.
     */
    private static void dragon(Graphics2D g2, CaptiveDraw captive) {
        float alpha = captive.alpha();
        float length = DRAGON_CELLS * captive.unit();
        AffineTransform before = g2.getTransform();
        g2.translate(captive.x(), captive.y());
        g2.rotate(captive.heading());
        Color fire = EffectLooks.color(EffectLook.DRAGON_FIRE);
        float step = SWATH_STEP_CELLS * captive.unit();
        for (int i = 0; i < SWATH_STEPS; i++) {
            g2.setColor(faded(fire, SWATH_ALPHA * (SWATH_STEPS - i) / SWATH_STEPS * alpha));
            g2.fill(new Rectangle2D.Float(-step * (i + 1), -captive.reach(), step, captive.reach() * 2));
        }
        AffineTransform flying = g2.getTransform();
        g2.scale(length, WING_CELLS * captive.unit());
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
