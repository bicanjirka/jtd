package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.render.AuraBreathDraw;
import td.ui.render.CastGatherDraw;
import td.ui.render.CastReleaseDraw;
import td.ui.render.EffectPulseDraw;
import td.ui.render.EnemyPulseDraw;
import td.ui.render.ShovedDraw;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;

/**
 * Paints the moments of an enemy's abilities: a caster gathering, a release in the colour of what it gave and shaped by
 * its family, an aura breathing; and a plain ring where one arrived.
 */
final class EnemyPulsePainter {

    private static final int EFFECT_PULSE_ALPHA = 130;
    private static final float EFFECT_PULSE_STROKE_WIDTH = 0.9f;

    private EnemyPulsePainter() {
    }

    static void paint(Graphics2D g2, EnemyPulseDraw pulse, int scale, SceneLight light) {
        switch (pulse) {
            case EffectPulseDraw arrival -> paint(g2, arrival);
            case CastReleaseDraw release -> CastArt.paintRelease(g2, release, scale);
            case CastGatherDraw gather -> CastArt.paintGather(g2, gather, scale);
            case AuraBreathDraw breath -> CastArt.paintBreath(g2, breath, scale);
            case ShovedDraw shoved -> CastArt.paintShoved(g2, shoved);
        }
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
}
