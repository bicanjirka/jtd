package td.ui.board;

import td.ui.paint.SceneLight;
import td.ui.render.AimDraw;
import td.ui.render.LevelSpellDraw;
import td.ui.render.PlayerSpellDraw;

import java.awt.Graphics2D;

/** Hands what the player's spells put on the board to the painter of its kind. */
final class PlayerSpellPainter {

    private PlayerSpellPainter() {
    }

    static void paint(Graphics2D g2, PlayerSpellDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case AimDraw aim -> AimPainter.paint(g2, aim, scale);
            case LevelSpellDraw spell -> LevelSpellPainter.paint(g2, spell, light);
        }
    }
}
