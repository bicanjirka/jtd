package td.ui.tower;

import td.ui.paint.Glows;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * A tower's idle lights, the only part of a still tower painted live: each breathes, flickers, glints, sweeps, sparks,
 * swirls or climbs as a rune on the wall clock, where its look's foundation puts it.
 */
final class TowerLightArt {

    private static final double BREATH_SECONDS = 3.4;
    private static final float BREATH_ALPHA = 0.34f;
    private static final float BREATH_ALPHA_SWING = 0.26f;
    private static final float BREATH_RADIUS_SWING = 0.16f;
    private static final float FLICKER_ALPHA = 0.5f;
    private static final double GLINT_SECONDS = 5.5;
    private static final double GLINT_SHOWS_SECONDS = 0.45;
    private static final double SWEEP_SECONDS = 7.0;
    private static final float SWEEP_ALPHA = 0.75f;
    private static final double SWEEP_HALF_WIDTH = Math.toRadians(16);

    private TowerLightArt() {
    }

    static void paint(Graphics2D g2, TowerSpriteDraw tower, int scale) {
        List<TowerFoundations.Light> lights = TowerFoundations.of(tower.look(), tower.tier(), tower.pose()).lights();
        if (lights.isEmpty()) {
            return;
        }
        double cos = Math.cos(tower.headingRadians());
        double sin = Math.sin(tower.headingRadians());
        double seconds = tower.lifeSeconds();
        int seed = tower.boardX() * 31 + tower.boardY();
        for (int i = 0; i < lights.size(); i++) {
            TowerFoundations.Light light = lights.get(i);
            double lx = light.turning() ? light.x() * cos - light.y() * sin : light.x();
            double ly = light.turning() ? light.x() * sin + light.y() * cos : light.y();
            float x = tower.centerX() + (float) (lx * scale);
            float y = tower.centerY() + (float) ((ly - TowerFoundations.LIFT * light.z()) * scale);
            float radius = (float) (light.radius() * scale);
            switch (light.life()) {
                case BREATH -> {
                    float breath = (float) Math.sin(2 * Math.PI * seconds / BREATH_SECONDS);
                    glow(g2, x, y, radius * (1f + BREATH_RADIUS_SWING * breath), light.color(),
                            BREATH_ALPHA + BREATH_ALPHA_SWING * breath);
                }
                case FLICKER -> {
                    float flick = (float) (0.5 * Math.sin(seconds * 23.0) + 0.3 * Math.sin(seconds * 37.7 + 1.3)
                            + 0.2 * Math.sin(seconds * 61.1 + 0.4));
                    glow(g2, x, y, radius * (1.15f + 0.45f * flick), light.color(), FLICKER_ALPHA + 0.3f * flick);
                }
                case GLINT -> {
                    double since = seconds % GLINT_SECONDS;
                    if (since < GLINT_SHOWS_SECONDS) {
                        float shine = (float) Math.sin(Math.PI * since / GLINT_SHOWS_SECONDS);
                        g2.setColor(faded(light.color(), shine));
                        g2.fill(glint(x, y, radius * (0.4f + 0.6f * shine)));
                    }
                }
                case SWEEP -> {
                    double turn = 2 * Math.PI * seconds / SWEEP_SECONDS;
                    g2.setPaint(new RadialGradientPaint(x, y, radius, new float[] {0f, 1f},
                            new Color[] {faded(light.color(), SWEEP_ALPHA), faded(light.color(), 0f)}));
                    g2.fill(ray(x, y, radius, turn));
                    g2.fill(ray(x, y, radius, turn + Math.PI));
                }
                case SPARKS -> TowerLifeArt.sparks(g2, x, y, radius, scale, light.color(), seconds, seed);
                case SWIRL -> TowerLifeArt.swirl(g2, x, y, radius, light.color(), seconds, seed);
                case RUNE -> TowerLifeArt.rune(g2, x, y, radius, light.color(), seconds,
                        (tower.centerY() - y) / (double) scale);
            }
        }
    }

    static void glow(Graphics2D g2, float x, float y, float radius, Color color, float alpha) {
        if (radius <= 0f || alpha <= 0f) {
            return;
        }
        Glows.paint(g2, x, y, radius, color, alpha);
    }

    private static Shape glint(float x, float y, float size) {
        float waist = size * 0.16f;
        Path2D.Float star = new Path2D.Float();
        star.moveTo(x, y - size);
        star.lineTo(x + waist, y - waist);
        star.lineTo(x + size, y);
        star.lineTo(x + waist, y + waist);
        star.lineTo(x, y + size);
        star.lineTo(x - waist, y + waist);
        star.lineTo(x - size, y);
        star.lineTo(x - waist, y - waist);
        star.closePath();
        return star;
    }

    private static Shape ray(float x, float y, float reach, double bearing) {
        Path2D.Float ray = new Path2D.Float();
        ray.moveTo(x, y);
        ray.lineTo(x + Math.cos(bearing - SWEEP_HALF_WIDTH) * reach, y + Math.sin(bearing - SWEEP_HALF_WIDTH) * reach);
        ray.lineTo(x + Math.cos(bearing + SWEEP_HALF_WIDTH) * reach, y + Math.sin(bearing + SWEEP_HALF_WIDTH) * reach);
        ray.closePath();
        return ray;
    }

    static Color faded(Color color, float alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(Math.clamp(alpha, 0f, 1f) * 255));
    }
}
