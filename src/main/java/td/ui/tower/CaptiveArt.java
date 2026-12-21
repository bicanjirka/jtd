package td.ui.tower;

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
 * A captive broken loose, flat and in its own fire: a daemon's head, or a yeti's over the ground its storm reaches,
 * drawn as a faint disc with a rim, or a dragon flying, a body between two wings and a tongue of fire behind it.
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
    /** A dragon's length and wingspan, in cells. */
    private static final float DRAGON_CELLS = 0.7f;
    private static final float WING_CELLS = 0.62f;
    /** A leaping tongue of Soulfire's head, in cells; its tail is this many heads long. */
    private static final float FLAME_HEAD_CELLS = 0.09f;
    private static final float FLAME_TAIL_HEADS = 3.2f;

    private CaptiveArt() {
    }

    static void paint(Graphics2D g2, CaptiveDraw captive) {
        switch (captive.creature()) {
            case DAEMON_HEAD -> head(g2, captive, EffectLook.SOUL_FIRE, EffectLook.SOUL_FIRE_CORE, true);
            case YETI -> {
                storm(g2, captive, EffectLooks.color(EffectLook.COLD_BREATH));
                head(g2, captive, EffectLook.COLD_BREATH, EffectLook.CRYO_BRIGHT, false);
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

    /** Its head: horned and slit-eyed for a daemon, round and pale for a yeti. */
    private static void head(Graphics2D g2, CaptiveDraw captive, EffectLook fire, EffectLook bright, boolean horned) {
        float alpha = captive.alpha();
        Color tone = EffectLooks.color(fire);
        float r = HEAD_CELLS * captive.size() * captive.unit();
        float x = captive.x();
        float y = captive.y() - CHIN_CELLS * captive.unit() - r * 0.9f;
        if (horned) {
            Path2D.Float horns = new Path2D.Float();
            horns.moveTo(x - r * 0.75f, y - r * 0.35f);
            horns.lineTo(x - r * 0.95f, y - r * 1.35f);
            horns.lineTo(x - r * 0.25f, y - r * 0.7f);
            horns.closePath();
            horns.moveTo(x + r * 0.75f, y - r * 0.35f);
            horns.lineTo(x + r * 0.95f, y - r * 1.35f);
            horns.lineTo(x + r * 0.25f, y - r * 0.7f);
            horns.closePath();
            g2.setColor(faded(EffectLooks.color(bright), alpha));
            g2.fill(horns);
        }
        g2.setColor(faded(horned ? tone : EffectLooks.color(bright), alpha));
        g2.fill(new Ellipse2D.Float(x - r, y - r * 0.9f, r * 2, r * 1.8f));
        Color eyes = horned ? EffectLooks.color(bright) : tone;
        g2.setColor(faded(eyes, alpha));
        float eyeY = y - r * 0.15f;
        if (horned) {
            Path2D.Float slits = new Path2D.Float();
            slits.moveTo(x - r * 0.65f, eyeY - r * 0.2f);
            slits.lineTo(x - r * 0.15f, eyeY + r * 0.05f);
            slits.lineTo(x - r * 0.6f, eyeY + r * 0.15f);
            slits.closePath();
            slits.moveTo(x + r * 0.65f, eyeY - r * 0.2f);
            slits.lineTo(x + r * 0.15f, eyeY + r * 0.05f);
            slits.lineTo(x + r * 0.6f, eyeY + r * 0.15f);
            slits.closePath();
            g2.fill(slits);
        } else {
            g2.fill(new Ellipse2D.Float(x - r * 0.6f, y - r * 0.45f, r * 1.2f, r * 1.05f));
            g2.setColor(faded(EffectLooks.color(EffectLook.COLD_BREATH_CORE), alpha));
            float eye = r * 0.16f;
            g2.fill(new Ellipse2D.Float(x - r * 0.32f - eye, eyeY - eye, eye * 2, eye * 2));
            g2.fill(new Ellipse2D.Float(x + r * 0.32f - eye, eyeY - eye, eye * 2, eye * 2));
        }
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

    /** A dragon along its heading: fire behind it, two swept wings, and its body over them. */
    private static void dragon(Graphics2D g2, CaptiveDraw captive) {
        float unit = captive.unit();
        float length = DRAGON_CELLS * unit;
        float span = WING_CELLS * unit;
        AffineTransform before = g2.getTransform();
        g2.translate(captive.x(), captive.y());
        g2.rotate(captive.heading());
        Path2D.Float fire = new Path2D.Float();
        fire.moveTo(-length * 0.4f, -length * 0.12f);
        fire.lineTo(-length * 1.4f, 0f);
        fire.lineTo(-length * 0.4f, length * 0.12f);
        fire.closePath();
        g2.setColor(faded(EffectLooks.color(EffectLook.EMBER), 0.8f * captive.alpha()));
        g2.fill(fire);
        Path2D.Float wings = new Path2D.Float();
        wings.moveTo(length * 0.15f, 0f);
        wings.lineTo(-length * 0.35f, -span);
        wings.lineTo(-length * 0.15f, 0f);
        wings.lineTo(-length * 0.35f, span);
        wings.closePath();
        g2.setColor(faded(EffectLooks.color(EffectLook.FIRE_CORE), captive.alpha()));
        g2.fill(wings);
        Path2D.Float body = new Path2D.Float();
        body.moveTo(length * 0.5f, 0f);
        body.lineTo(0f, -length * 0.14f);
        body.lineTo(-length * 0.5f, 0f);
        body.lineTo(0f, length * 0.14f);
        body.closePath();
        g2.setColor(faded(EffectLooks.color(EffectLook.DRAGON_FIRE), captive.alpha()));
        g2.fill(body);
        g2.setTransform(before);
    }

    private static Color faded(Color color, float alpha) {
        return ColorAlpha.withAlpha(color, Math.round(255 * Math.clamp(alpha, 0f, 1f)));
    }
}
