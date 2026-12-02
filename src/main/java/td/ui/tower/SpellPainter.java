package td.ui.tower;

import td.ui.render.CurseDraw;
import td.ui.render.DoomHeadDraw;
import td.ui.render.HexAuraDraw;
import td.ui.render.ShockDraw;
import td.ui.render.SpellBlastDraw;
import td.ui.render.SpellDraw;
import td.ui.render.SpellOrbDraw;
import td.ui.render.ThunderboltDraw;

import java.awt.Graphics2D;

/** Paints a spellcasting Burst's spells, each in its own art. */
public final class SpellPainter {

    void paint(Graphics2D g2, SpellDraw spell) {
        switch (spell) {
            case SpellOrbDraw orb -> SpellShotArt.orb(g2, orb);
            case CurseDraw curse -> SpellShotArt.curse(g2, curse);
            case ShockDraw shock -> SpellBlastArt.shock(g2, shock);
            case ThunderboltDraw bolt -> SpellShotArt.thunderbolt(g2, bolt);
            case SpellBlastDraw blast -> SpellBlastArt.blast(g2, blast);
            case HexAuraDraw aura -> HexArt.aura(g2, aura);
            case DoomHeadDraw head -> HexArt.doomHead(g2, head);
        }
    }
}
