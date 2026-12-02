package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.render.AuraBreathDraw;
import td.ui.render.CastGatherDraw;
import td.ui.render.CastReleaseDraw;
import td.ui.render.EffectPulseDraw;
import td.ui.render.EnemyPulseDraw;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * Paints the rings of a moment on an enemy: an ability taking effect, out to its reach and shaped by what it does so a
 * heal, a ward, a summons and a hex read apart even where their colours merge; and a plain ring where one arrived.
 */
final class EnemyPulsePainter {

    private static final int EFFECT_PULSE_ALPHA = 130;
    private static final float EFFECT_PULSE_STROKE_WIDTH = 0.9f;
    private static final float MOST_ALPHA = 190f;
    private static final float STROKE_SHARE = 0.11f;
    private static final float DETAIL_SHARE = 0.35f;
    private static final float INNER_RING_SHARE = 0.78f;
    private static final int TICKS = 12;
    private static final int SPOKES = 6;
    private static final int JAGS = 16;
    private static final float JAG_SHARE = 0.12f;
    private static final double TURN_RADIANS = Math.PI / 3;
    private static final int GUST_ARCS = 3;
    private static final int GUST_ARC_DEGREES = 70;

    private EnemyPulsePainter() {
    }

    static void paint(Graphics2D g2, EnemyPulseDraw pulse, int scale, SceneLight light) {
        switch (pulse) {
            case EffectPulseDraw arrival -> paint(g2, arrival);
            case CastReleaseDraw release -> paint(g2, release);
            case CastGatherDraw gather -> paintGather(g2, gather, scale, light);
            case AuraBreathDraw breath -> paintBreath(g2, breath, scale, light);
        }
    }

    /** An enemy gathering an ability before it casts; none is drawn yet. */
    static void paintGather(Graphics2D g2, CastGatherDraw gather, int scale, SceneLight light) {
    }

    /** An aura breathing out on the ground; none is drawn yet. */
    static void paintBreath(Graphics2D g2, AuraBreathDraw breath, int scale, SceneLight light) {
    }

    /** A ring growing from nothing as it fades; quiet, since many can fire at once. */
    static void paint(Graphics2D g2, EffectPulseDraw pulse) {
        float radius = pulse.radius() * pulse.progress();
        if (radius <= 0) {
            return;
        }
        Stroke saved = g2.getStroke();
        g2.setColor(ColorAlpha.withAlpha(MarkerLooks.color(pulse.look()),
                Math.round((1f - pulse.progress()) * EFFECT_PULSE_ALPHA)));
        g2.setStroke(new BasicStroke(EFFECT_PULSE_STROKE_WIDTH));
        g2.draw(new Ellipse2D.Float(pulse.centerX() - radius, pulse.centerY() - radius, radius * 2, radius * 2));
        g2.setStroke(saved);
    }

    static void paint(Graphics2D g2, CastReleaseDraw release) {
        float progress = release.progress();
        float alpha = (1f - progress) * MOST_ALPHA;
        if (alpha <= 0f) {
            return;
        }
        Stroke saved = g2.getStroke();
        g2.setColor(ColorAlpha.withAlpha(EnemyLooks.castColor(release.look()), Math.round(alpha)));
        g2.setStroke(new BasicStroke(Math.max(0.6f, release.scale() * STROKE_SHARE), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        float x = release.centerX();
        float y = release.centerY();
        float detail = release.scale() * DETAIL_SHARE;
        // A summons draws in towards the caster; everything else spreads out to its reach.
        float radius = switch (release.look()) {
            case SUMMON -> release.radius() * (1f - progress * 0.8f);
            case HEAL, WARD, BOON, SHOVE, REWIND, HEX -> release.radius() * (0.25f + 0.75f * progress);
        };
        switch (release.look()) {
            case HEAL -> {
                ring(g2, x, y, radius);
                for (int i = 0; i < 4; i++) {
                    double angle = i * Math.PI / 2 + Math.PI / 4;
                    plus(g2, x + (float) Math.cos(angle) * radius, y + (float) Math.sin(angle) * radius - detail * progress,
                            detail);
                }
            }
            case WARD -> {
                ring(g2, x, y, radius);
                ring(g2, x, y, radius * INNER_RING_SHARE);
            }
            case BOON -> {
                ring(g2, x, y, radius);
                spokes(g2, x, y, radius, radius + detail, SPOKES, 0.0);
            }
            case SUMMON -> {
                ring(g2, x, y, radius);
                spokes(g2, x, y, radius - detail, radius, 4, Math.PI / 4);
            }
            case SHOVE -> {
                for (int i = 0; i < GUST_ARCS; i++) {
                    float r = radius * (1f - i * 0.18f);
                    g2.draw(new Arc2D.Float(x - r, y - r, r * 2, r * 2, i * 120f, GUST_ARC_DEGREES, Arc2D.OPEN));
                }
            }
            case REWIND -> {
                ring(g2, x, y, radius);
                spokes(g2, x, y, radius - detail, radius, TICKS, -progress * TURN_RADIANS);
            }
            case HEX -> g2.draw(jagged(x, y, radius, radius * JAG_SHARE));
        }
        g2.setStroke(saved);
    }

    private static void ring(Graphics2D g2, float x, float y, float radius) {
        if (radius > 0f) {
            g2.draw(new Ellipse2D.Float(x - radius, y - radius, radius * 2, radius * 2));
        }
    }

    private static void plus(Graphics2D g2, float x, float y, float size) {
        g2.draw(new Line2D.Float(x - size / 2, y, x + size / 2, y));
        g2.draw(new Line2D.Float(x, y - size / 2, x, y + size / 2));
    }

    private static void spokes(Graphics2D g2, float x, float y, float from, float to, int count, double turn) {
        for (int i = 0; i < count; i++) {
            double angle = turn + i * 2 * Math.PI / count;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            g2.draw(new Line2D.Float(x + cos * from, y + sin * from, x + cos * to, y + sin * to));
        }
    }

    private static Path2D jagged(float x, float y, float radius, float jag) {
        Path2D path = new Path2D.Float();
        for (int i = 0; i <= JAGS * 2; i++) {
            double angle = i * Math.PI / JAGS;
            float r = i % 2 == 0 ? radius + jag : radius - jag;
            float px = x + (float) Math.cos(angle) * r;
            float py = y + (float) Math.sin(angle) * r;
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        return path;
    }
}
