package td.ui.board;

import td.ui.paint.SceneLight;
import td.ui.render.AmberDraw;
import td.ui.render.AmberTakeDraw;
import td.ui.render.BreachDraw;
import td.ui.render.HoneyCatchDraw;
import td.ui.render.HoneyDraw;
import td.ui.render.LevelSpellDraw;
import td.ui.render.LoftDraw;
import td.ui.render.MoraleDraw;
import td.ui.render.SplashDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;

/** Hands what a level's own spells show to the art of each. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LevelSpellPainter {

    private LevelSpellPainter() {
    }

    static void paint(Graphics2D g2, LevelSpellDraw draw, SceneLight light) {
        switch (draw) {
            case MoraleDraw morale -> MoraleArt.paint(g2, morale);
            case BreachDraw breach -> BreachArt.paint(g2, breach, light);
            case AmberDraw amber -> AmberArt.paint(g2, amber);
            case AmberTakeDraw take -> AmberArt.paintTake(g2, take);
            case HoneyDraw honey -> HoneyArt.paint(g2, honey);
            case HoneyCatchDraw held -> HoneyArt.paintCatch(g2, held, light);
            case LoftDraw loft -> LoftArt.paint(g2, loft);
            case SplashDraw splash -> SplashArt.paint(g2, splash);
        }
    }
}
