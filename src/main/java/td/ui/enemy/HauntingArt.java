package td.ui.enemy;

import td.ui.render.HauntingBossDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;

/** Paints what the Haunting has round it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class HauntingArt {

    private HauntingArt() {
    }

    static void paintOf(Graphics2D g2, HauntingBossDraw draw) {
    }
}
