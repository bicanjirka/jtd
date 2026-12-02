package td.ui.enemy;

import td.ui.paint.GlyphShapes;
import td.ui.render.EnemyEmissionDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints what rises off an enemy, or falls from it, while a status runs: flames, bubbles, drops, flakes, plus signs and
 * the stars of a daze. Every particle is a pure function of the clock and the enemy's seed, so nothing is stored.
 */
final class EnemyRisingArt {

    private static final FireColors BURN_FIRE = new FireColors(new Color(0xFF, 0x6A, 0x1A), new Color(0xFF, 0xD3, 0x4D),
            new Color(0xFF, 0xB3, 0x47));
    private static final FireColors SOUL_FIRE = new FireColors(new Color(0x3F, 0x7D, 0xFF), new Color(0xD5, 0xE6, 0xFF),
            new Color(0x9F, 0xC2, 0xFF));

    private static final Color BUBBLE_FILL = new Color(190, 235, 60);
    private static final Color BUBBLE_RIM = new Color(0xC4, 0xEE, 0x4A);
    private static final Color BLOOD_DROP = new Color(0xE3, 0x2D, 0x3C);
    private static final Color BLOOD_SPLAT = new Color(0xB8, 0x1F, 0x2D);

    private static final Color HEAL_PLUS = new Color(0x7D, 0xFF, 0xA0);
    private static final Color DAZE_STAR = new Color(0xFF, 0xE4, 0x6A);

    /** A flame grows with a body up to this radius; beyond it a bigger body burns wider, not taller, and keeps its badge clear. */
    private static final float TALLEST_FLAME_RADIUS = 12f;

    /** Below this radius on screen a body emits the least, at {@link #TINY_BODY_EMISSION} of the full amount. */
    private static final float TINY_BODY_RADIUS = 5.5f;
    private static final float FULL_EMISSION_RADIUS = 7.9f;
    private static final float TINY_BODY_EMISSION = 0.4f;
    /** What an almost empty pool still shows, of what a full one does. */
    private static final float EMPTY_POOL_EMISSION = 0.55f;
    private static final int MOST_PLUS_SIGNS = 5;
    private static final int DAZE_STARS = 3;

    private EnemyRisingArt() {
    }

    /** One fire: its outer flame, its inner flame and its embers. */
    private record FireColors(Color outer, Color inner, Color ember) {
    }

    /** What the amount a body emits is cut to by its size, so a swarm of tiny bodies doesn't become noise. */
    private static float sizeShare(float r) {
        return Math.clamp(TINY_BODY_EMISSION + (r - TINY_BODY_RADIUS) / (FULL_EMISSION_RADIUS - TINY_BODY_RADIUS)
                * (1f - TINY_BODY_EMISSION), TINY_BODY_EMISSION, 1f);
    }

    private static Path2D teardrop(double x, double y, double w, double h) {
        Path2D.Double drop = new Path2D.Double();
        drop.moveTo(x, y - h);
        drop.curveTo(x + w, y - h * 0.35, x + w, y, x, y);
        drop.curveTo(x - w, y, x - w, y - h * 0.35, x, y - h);
        drop.closePath();
        return drop;
    }

    static void paintEmission(Graphics2D g2, EnemyEmissionDraw emission) {
        AffineTransform save = g2.getTransform();
        Stroke stroke = g2.getStroke();
        EnemyEffects.enter(g2, emission.x(), emission.y());
        float r = EnemyEffects.toScreen(emission.scale());
        switch (emission.look()) {
            case BURN -> paintFire(g2, emission, r, BURN_FIRE);
            case SOULFIRE -> paintFire(g2, emission, r, SOUL_FIRE);
            case POISON -> paintBubbles(g2, emission, r);
            case BLEED -> paintBlood(g2, emission, r);
            case CHILL -> paintFlakes(g2, emission, r);
            case HEAL -> paintPlusSigns(g2, emission, r);
            case DAZE -> paintStars(g2, emission, r);
        }
        g2.setStroke(stroke);
        g2.setTransform(save);
    }

    /** How much a pool emits: its fullness between a visible minimum and everything, within what the body's size allows. */
    private static float poolEmission(float amount, float r) {
        return sizeShare(r) * (EMPTY_POOL_EMISSION + (1f - EMPTY_POOL_EMISSION) * amount);
    }

    /** Flames licking upward and embers drifting off them. */
    private static void paintFire(Graphics2D g2, EnemyEmissionDraw e, float r, FireColors fire) {
        double t = e.seconds();
        float emit = poolEmission(e.amount(), r);
        float tall = Math.min(r, TALLEST_FLAME_RADIUS);
        int flames = Math.max(1, Math.round((4f + r / 7f) * emit));
        for (int i = 0; i < flames; i++) {
            double s = e.seed() + i * 7.3;
            double p = EnemyEffects.frac(t * (1.5 + EnemyEffects.hash(s) * 0.8) + EnemyEffects.hash(s + 1));
            double x = (EnemyEffects.hash(s + 2) * 2 - 1) * r * 0.85 + Math.sin(t * 7 + s) * r * 0.06;
            double y = -r * (0.05 + EnemyEffects.hash(s + 3) * 0.55) - p * tall * 1.05;
            double size = (1 - p) * tall * 0.6 + 1;
            g2.setColor(EnemyEffects.faded(fire.outer(), Math.min(1.0, (1 - p) * 1.5) * 0.95 * e.alpha()));
            g2.fill(teardrop(x, y, size * 0.62, size * 1.7));
            g2.setColor(EnemyEffects.faded(fire.inner(), Math.min(1.0, (1 - p) * 1.3) * e.alpha()));
            g2.fill(teardrop(x, y - size * 0.05, size * 0.3, size * 0.95));
        }
        int embers = Math.round(2f * emit);
        for (int i = 0; i < embers; i++) {
            double s = e.seed() + i * 3.1 + 40;
            double p = EnemyEffects.frac(t * 0.9 + EnemyEffects.hash(s));
            g2.setColor(EnemyEffects.faded(fire.ember(), (1 - p) * e.alpha()));
            g2.fill(new Rectangle2D.Double((EnemyEffects.hash(s + 1) * 2 - 1) * r + Math.sin(t * 4 + s) * 2, -r * 0.8 - p * tall * 2.1, 1.4, 1.4));
        }
    }

    /** Slow bubbles rising and popping: slow where fire is fast. */
    private static void paintBubbles(Graphics2D g2, EnemyEmissionDraw e, float r) {
        double t = e.seconds();
        int bubbles = Math.max(1, Math.round(4f * poolEmission(e.amount(), r)));
        g2.setStroke(new BasicStroke(1f));
        for (int i = 0; i < bubbles; i++) {
            double s = e.seed() + i * 5.7;
            double p = EnemyEffects.frac(t * 0.55 + EnemyEffects.hash(s));
            double x = (EnemyEffects.hash(s + 1) * 2 - 1) * r * 0.85 + Math.sin(t * 2.4 + s) * 1.8;
            double y = -r * 0.1 - p * r * 1.75;
            double pop = p > 0.86 ? (p - 0.86) / 0.14 : 0;
            double size = (1.1 + EnemyEffects.hash(s + 2) * 1.8 + p * 1.1) * (1 + pop * 0.9);
            double alpha = (1 - pop) * Math.min(1.0, p * 6) * e.alpha();
            Shape bubble = new Ellipse2D.Double(x - size, y - size, size * 2, size * 2);
            g2.setColor(EnemyEffects.faded(BUBBLE_FILL, 0.35 * alpha));
            g2.fill(bubble);
            g2.setColor(EnemyEffects.faded(BUBBLE_RIM, alpha));
            g2.draw(bubble);
        }
    }

    /** Drops falling and splatting just under the body; falling tells it apart from everything that rises. */
    private static void paintBlood(Graphics2D g2, EnemyEmissionDraw e, float r) {
        double t = e.seconds();
        int drops = Math.max(1, Math.round(3f * sizeShare(r)));
        for (int i = 0; i < drops; i++) {
            double s = e.seed() + i * 4.4;
            double p = EnemyEffects.frac(t * 0.85 + EnemyEffects.hash(s));
            double x = (EnemyEffects.hash(s + 1) * 2 - 1) * r * 0.75;
            if (p < 0.8) {
                double q = p / 0.8;
                g2.setColor(EnemyEffects.faded(BLOOD_DROP, e.alpha()));
                g2.fill(teardrop(x, r * 0.75 + q * q * r * 1.15 + 1, 1.7, 4.2));
            } else {
                g2.setColor(EnemyEffects.faded(BLOOD_SPLAT, (1 - p) / 0.2 * 0.8 * e.alpha()));
                g2.fill(new Ellipse2D.Double(x - 2.8, r * 1.9 - 1, 5.6, 2));
            }
        }
    }

    /** Flakes falling around the body, more of them as the chill deepens. */
    private static void paintFlakes(Graphics2D g2, EnemyEmissionDraw e, float r) {
        double t = e.seconds();
        int flakes = Math.max(1, Math.round((2 + Math.round(e.amount() * 4)) * sizeShare(r)));
        g2.setStroke(new BasicStroke(0.9f));
        for (int i = 0; i < flakes; i++) {
            double s = e.seed() + i * 8.2;
            double p = EnemyEffects.frac(t * 0.42 + EnemyEffects.hash(s));
            AffineTransform save = g2.getTransform();
            g2.translate((EnemyEffects.hash(s + 1) * 2 - 1) * r * 1.2 + Math.sin(t * 1.6 + s) * 2, -r * 1.1 + p * r * 2.5);
            g2.rotate(t + s);
            g2.setColor(EnemyEffects.faded(EnemyEffects.FLAKE, Math.sin(p * Math.PI) * 0.95 * e.alpha()));
            double arm = 1.5 + EnemyEffects.hash(s + 2);
            for (int spoke = 0; spoke < 3; spoke++) {
                double q = spoke * Math.PI / 3;
                g2.draw(new Line2D.Double(Math.cos(q) * arm, Math.sin(q) * arm, -Math.cos(q) * arm, -Math.sin(q) * arm));
            }
            g2.setTransform(save);
        }
    }

    /** Small plus signs rising; each cycle one comes up somewhere new, so a slow heal never looks like a fixture. */
    private static void paintPlusSigns(Graphics2D g2, EnemyEmissionDraw e, float r) {
        double t = e.seconds();
        int signs = Math.max(1, Math.round((1 + (MOST_PLUS_SIGNS - 1) * e.amount()) * sizeShare(r)));
        for (int i = 0; i < signs; i++) {
            double s = e.seed() + i * 6.1;
            double cycle = t * 0.7 + (double) i / signs + EnemyEffects.hash(s) * 0.2;
            double p = EnemyEffects.frac(cycle);
            double x = (EnemyEffects.hash(s + Math.floor(cycle)) * 2 - 1) * r * 0.95;
            double y = -r * 0.15 - p * r * 1.9;
            double arm = 1.5 + 1.4 * Math.sin(p * Math.PI);
            g2.setColor(EnemyEffects.faded(HEAL_PLUS, Math.sin(p * Math.PI) * e.alpha()));
            g2.fill(new Rectangle2D.Double(x - arm, y - arm * 0.34, arm * 2, arm * 0.68));
            g2.fill(new Rectangle2D.Double(x - arm * 0.34, y - arm, arm * 0.68, arm * 2));
        }
    }

    /** Stars circling the head, nearer ones larger and brighter. */
    private static void paintStars(Graphics2D g2, EnemyEmissionDraw e, float r) {
        double t = e.seconds();
        double rx = r * 0.95 + 2.5;
        double ry = 2.8 + r * 0.12;
        double cy = -r * 1.25 - 3;
        for (int i = 0; i < DAZE_STARS; i++) {
            double angle = t * 3.6 + i * EnemyEffects.TAU / DAZE_STARS;
            double depth = (Math.sin(angle) + 1) / 2;
            AffineTransform save = g2.getTransform();
            g2.translate(Math.cos(angle) * rx, cy + Math.sin(angle) * ry);
            g2.setColor(EnemyEffects.faded(DAZE_STAR, (0.45 + 0.55 * depth) * e.alpha()));
            float size = (float) (1.7 + 1.2 * depth);
            g2.fill(GlyphShapes.starShape(5, size, size * 0.45f));
            g2.setTransform(save);
        }
    }
}
