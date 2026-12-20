package td.ui.enemy;

import td.ui.paint.SceneLight;
import td.ui.render.ArrivalDraw;
import td.ui.render.AuraBreathDraw;
import td.ui.render.CastGatherDraw;
import td.ui.render.CastReleaseDraw;
import td.ui.render.EnemyPulseDraw;
import td.ui.render.ShovedDraw;

import java.awt.Graphics2D;

/**
 * Paints the moments of an enemy's abilities: a caster gathering, a release in the colour of what it gave and shaped by
 * its family, an aura breathing; and a plain ring where one arrived.
 */
final class EnemyPulsePainter {

    private EnemyPulsePainter() {
    }

    static void paint(Graphics2D g2, EnemyPulseDraw pulse, int scale, SceneLight light) {
        switch (pulse) {
            case ArrivalDraw arrival -> CastArt.paintArrival(g2, arrival);
            case CastReleaseDraw release -> CastArt.paintRelease(g2, release, scale);
            case CastGatherDraw gather -> CastArt.paintGather(g2, gather, scale);
            case AuraBreathDraw breath -> CastArt.paintBreath(g2, breath, scale);
            case ShovedDraw shoved -> CastArt.paintShoved(g2, shoved);
        }
    }
}
