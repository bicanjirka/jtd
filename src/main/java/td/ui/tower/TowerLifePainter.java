package td.ui.tower;

import td.ui.paint.SceneLight;
import td.ui.render.FlockDraw;
import td.ui.render.MissileRingDraw;
import td.ui.render.NestDraw;
import td.ui.render.TowerDepartDraw;
import td.ui.render.TowerGlowDraw;
import td.ui.render.TowerLifeDraw;

import java.awt.Graphics2D;

/** Paints what lives round a tower beyond its own picture, each in its own art. */
final class TowerLifePainter {

    private TowerLifePainter() {
    }

    static void paint(Graphics2D g2, TowerLifeDraw life, int scale, SceneLight light) {
        switch (life) {
            case MissileRingDraw ring -> NestArt.missileRing(g2, ring);
            case NestDraw nest -> NestArt.paint(g2, nest, scale, light);
            case FlockDraw flock -> FlockArt.birds(g2, flock);
            case TowerDepartDraw depart -> TowerDepartureArt.paint(g2, depart, scale, light);
            case TowerGlowDraw glow -> TowerGlowArt.paint(g2, glow, scale, light);
        }
    }
}
