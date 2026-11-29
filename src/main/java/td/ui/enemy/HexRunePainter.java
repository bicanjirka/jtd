package td.ui.enemy;

import td.ui.render.HexRuneDraw;

import java.awt.Graphics2D;

/** Paints a hex's rune over the enemy that carries it: the rune is its caster's art, not the enemy's. */
@FunctionalInterface
public interface HexRunePainter {
    void paint(Graphics2D g2, HexRuneDraw rune);
}
