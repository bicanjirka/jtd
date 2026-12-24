package td.ui.tower;

import td.ui.paint.SceneLight;
import td.ui.render.EagleFlightDraw;
import td.ui.render.FlockDraw;
import td.ui.render.MenhirDraw;
import td.ui.render.MenhirGroundDraw;
import td.ui.render.ThrownLightDraw;
import td.ui.render.TowerBandDraw;
import td.ui.render.TowerCutDraw;
import td.ui.render.TowerDarkDraw;
import td.ui.render.TowerDepartDraw;
import td.ui.render.TowerLifeDraw;
import td.ui.render.TowerSeamDraw;
import td.ui.render.TowerSnagDraw;
import td.ui.render.TowerWakeDraw;

import java.awt.Graphics2D;

/** Paints what lives round a tower beyond its own picture, each in its own art. */
final class TowerLifePainter {

    private TowerLifePainter() {
    }

    static void paint(Graphics2D g2, TowerLifeDraw life, int scale, SceneLight light) {
        switch (life) {
            case FlockDraw flock -> FlockArt.birds(g2, flock);
            case EagleFlightDraw eagles -> FlockArt.eagles(g2, eagles);
            case TowerDepartDraw depart -> TowerDepartureArt.paint(g2, depart, scale, light);
            case TowerCutDraw cut -> TowerCutArt.paint(g2, cut, scale, light);
            case TowerDarkDraw dark -> TowerDarkArt.paint(g2, dark, scale);
            case TowerWakeDraw wake -> TowerDarkArt.paint(g2, wake, scale);
            case TowerSeamDraw seam -> TowerCutArt.paintSeam(g2, seam, scale);
            case TowerBandDraw band -> TowerHoldArt.bands(g2, band.sprite(), scale);
            case TowerSnagDraw snag -> TowerHoldArt.snag(g2, snag.sprite(), scale);
            case MenhirDraw menhir -> MenhirArt.paint(g2, menhir, light);
            case MenhirGroundDraw ground -> MenhirGroundArt.paint(g2, ground);
            case ThrownLightDraw thrown -> LightfallArt.paint(g2, thrown, scale);
        }
    }
}
