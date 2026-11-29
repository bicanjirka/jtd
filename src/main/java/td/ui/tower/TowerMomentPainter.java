package td.ui.tower;

import td.ui.render.CasingDraw;
import td.ui.render.EmbersDraw;
import td.ui.render.FootDustDraw;
import td.ui.render.MuzzleBlastDraw;
import td.ui.render.PumpSteamDraw;
import td.ui.render.ShellCarryDraw;
import td.ui.render.SteamDraw;
import td.ui.render.TowerMomentDraw;

import java.awt.Graphics2D;

/** Paints what a tower does for a moment round its own body, each in its own art. */
final class TowerMomentPainter {

    void paint(Graphics2D g2, TowerMomentDraw moment) {
        switch (moment) {
            case CasingDraw casing -> TowerMomentArt.casing(g2, casing);
            case SteamDraw steam -> TowerMomentArt.steam(g2, steam);
            case ShellCarryDraw carry -> TowerMomentArt.shellCarry(g2, carry);
            case MuzzleBlastDraw blast -> TowerMomentArt.muzzleBlast(g2, blast);
            case FootDustDraw dust -> TowerMomentArt.footDust(g2, dust);
            case PumpSteamDraw steam -> TowerMomentArt.pumpSteam(g2, steam);
            case EmbersDraw embers -> TowerMomentArt.embers(g2, embers);
        }
    }
}
