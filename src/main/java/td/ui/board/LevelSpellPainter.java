package td.ui.board;

import td.ui.paint.SceneLight;
import td.ui.render.BreachDraw;
import td.ui.render.LevelSpellDraw;
import td.ui.render.TetherCordDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;

/** Paints what a level's own spells leave: the Tether's cord and loop, and a breach in the floor. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LevelSpellPainter {

    private LevelSpellPainter() {
    }

    static void paint(Graphics2D g2, LevelSpellDraw draw, SceneLight light) {
        switch (draw) {
            case TetherCordDraw tether -> TetherArt.paint(g2, tether);
            case BreachDraw breach -> BreachArt.paint(g2, breach, light);
        }
    }
}
