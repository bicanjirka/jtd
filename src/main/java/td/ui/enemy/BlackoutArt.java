package td.ui.enemy;

import td.ui.render.BlackoutBossDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;

/** Paints what the Blackout has round it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BlackoutArt {

    private BlackoutArt() {
    }

    static void paintOf(Graphics2D g2, BlackoutBossDraw draw) {
    }
}
