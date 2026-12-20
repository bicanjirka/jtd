package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;

/** The round light and the rings of a boss with none of its own. */
final class PlainAura implements BossAura {

    static final PlainAura PLAIN = new PlainAura();

    private static final float[] WAVE_WIDTHS = {0.6875f, 0.34375f, 0.125f, 0.05f};
    private static final float[] WAVE_ALPHAS = {0.05f, 0.08f, 0.2f, 0.85f};

    @Override
    public void light(Graphics2D g2, BossLightDraw light, int cell) {
        Color color = BossLooks.of(light.look()).light(light.last());
        Glows.paint(g2, light.x(), light.y(), light.radius(), color, light.strength() * 0.6);
        Glows.paint(g2, light.x(), light.y(), light.radius() * 0.5, color, light.strength() * 0.6);
    }

    @Override
    public void wave(Graphics2D g2, BossWaveDraw wave, int cell) {
        double t = wave.share();
        if (wave.moment() == BossWaveDraw.Moment.GATHERS) {
            for (int i = 0; i < 4; i++) {
                double in = t * 4 - i;
                if (in > 0 && in < 1) {
                    ring(g2, wave, wave.reach() * (1 - Easing.inOut(in)), in * (0.4 + 0.6 * t), cell);
                }
            }
            return;
        }
        ring(g2, wave, wave.reach() * (0.04 + 0.96 * Easing.out(t)), 1 - t, cell);
    }

    private static void ring(Graphics2D g2, BossWaveDraw wave, double radius, double strength, int cell) {
        Color color = BossLooks.of(wave.look()).light(wave.last());
        Stroke stroke = g2.getStroke();
        for (int i = 0; i < WAVE_WIDTHS.length; i++) {
            double r = Math.max(1, radius - WAVE_WIDTHS[i] * cell / 2);
            g2.setStroke(new BasicStroke(WAVE_WIDTHS[i] * cell));
            g2.setColor(EnemyEffects.faded(i == 3 ? BeingPainter.mix(color, Color.WHITE, 0.4) : color, WAVE_ALPHAS[i] * strength));
            g2.draw(new Ellipse2D.Double(wave.x() - r, wave.y() - r, r * 2, r * 2));
        }
        g2.setStroke(stroke);
    }
}
