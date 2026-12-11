package td.ui.enemy;

import td.ui.render.ImmaculateBossDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;

/** Paints what the Immaculate has round it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ImmaculateArt {

    private ImmaculateArt() {
    }

    static void paintOf(Graphics2D g2, ImmaculateBossDraw draw) {
    }
}
