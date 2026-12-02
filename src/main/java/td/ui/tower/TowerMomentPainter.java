package td.ui.tower;

import td.ui.paint.SceneLight;
import td.ui.render.CasingDraw;
import td.ui.render.EmbersDraw;
import td.ui.render.FootDustDraw;
import td.ui.render.MuzzleBlastDraw;
import td.ui.render.PumpSteamDraw;
import td.ui.render.ShellCarryDraw;
import td.ui.render.SteamDraw;
import td.ui.render.TowerMomentDraw;

import java.awt.Graphics2D;

/** Paints what a tower does for a moment round its own body, each in its own art, in the scene's light. */
final class TowerMomentPainter {

    void paint(Graphics2D g2, TowerMomentDraw moment, int scale, SceneLight light) {
        switch (moment) {
            case CasingDraw casing -> TowerMomentArt.casing(g2, casing, scale, light);
            case SteamDraw steam -> TowerMomentArt.steam(g2, steam, scale, light);
            case ShellCarryDraw carry -> TowerMomentArt.shellCarry(g2, carry, scale);
            case MuzzleBlastDraw blast -> TowerMomentArt.muzzleBlast(g2, blast, scale, light);
            case FootDustDraw dust -> TowerMomentArt.footDust(g2, dust, scale, light);
            case PumpSteamDraw steam -> TowerMomentArt.pumpSteam(g2, steam, scale, light);
            case EmbersDraw embers -> TowerMomentArt.embers(g2, embers, scale, light);
        }
    }
}
