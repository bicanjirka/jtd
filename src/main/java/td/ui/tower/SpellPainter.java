package td.ui.tower;

import td.ui.paint.SceneLight;
import td.ui.render.ArcJumpDraw;
import td.ui.render.CasterBoltDraw;
import td.ui.render.CurseDraw;
import td.ui.render.DoomHeadDraw;
import td.ui.render.EffigyDollDraw;
import td.ui.render.HexAuraDraw;
import td.ui.render.ShockDraw;
import td.ui.render.SpellBlastDraw;
import td.ui.render.SpellBlastGroundDraw;
import td.ui.render.SpellDraw;
import td.ui.render.SpellOrbDraw;
import td.ui.render.StormCloudDraw;
import td.ui.render.ThunderboltDraw;

import java.awt.Graphics2D;

/** Paints a Burst's spells, where its shots land and an enemy's strike at the towers, each in its own art. */
public final class SpellPainter {

    void paint(Graphics2D g2, SpellDraw spell, int scale, SceneLight light) {
        switch (spell) {
            case SpellOrbDraw orb -> SpellShotArt.orb(g2, orb, scale);
            case ArcJumpDraw jump -> SpellShotArt.arcJump(g2, jump);
            case CasterBoltDraw bolt -> CasterBoltArt.paint(g2, bolt);
            case CurseDraw curse -> SpellShotArt.curse(g2, curse, scale);
            case ShockDraw shock -> SpellBlastArt.shock(g2, shock, scale);
            case ThunderboltDraw bolt -> SpellShotArt.thunderbolt(g2, bolt);
            case StormCloudDraw cloud -> SpellShotArt.stormCloud(g2, cloud);
            case SpellBlastDraw blast -> SpellBlastArt.standing(g2, blast);
            case SpellBlastGroundDraw ground -> SpellBlastArt.ground(g2, ground);
            case HexAuraDraw aura -> HexArt.aura(g2, aura);
            case DoomHeadDraw head -> HexArt.doomHead(g2, head);
            case EffigyDollDraw doll -> HexArt.doll(g2, doll);
        }
    }
}
