package td.ui.tower;

import td.ui.render.BulletDraw;
import td.ui.render.BulletHitDraw;
import td.ui.render.ExecutionDraw;
import td.ui.render.LaserDraw;
import td.ui.render.RifleShotDraw;
import td.ui.render.ShockWakeDraw;

import java.awt.Graphics2D;

/** Paints a Sniper's shots, from the sight's line to what they strike. */
final class RifleShotPainter {

    void paint(Graphics2D g2, RifleShotDraw shot) {
        switch (shot) {
            case LaserDraw laser -> SniperShotArt.laser(g2, laser);
            case BulletDraw bullet -> SniperShotArt.bullet(g2, bullet);
            case BulletHitDraw hit -> SniperHitArt.hit(g2, hit);
            case ShockWakeDraw wake -> ShockWakeArt.wake(g2, wake);
            case ExecutionDraw execution -> SniperHitArt.execution(g2, execution);
        }
    }
}
