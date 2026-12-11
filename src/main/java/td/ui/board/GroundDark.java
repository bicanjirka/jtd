package td.ui.board;

import td.board.BoardMood;
import td.ui.board.GroundPainter.Opening;
import td.ui.paint.ColorAlpha;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;

/**
 * Lays a boss's dark over the ground's picture: the floor sinks toward black in its own hue, and where the fight opens
 * the ground, its motif tears wide and lights what is left, or is washed from the floor, in the light as in the dark.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundDark {

    private static final float BLACKEST = 0.95f;
    /** What is left of the floor's colour in the black. */
    private static final float HUE_LEFT = 0.14f;

    private GroundDark() {
    }

    /** {@code g2} draws in the board pixels of {@code layout}. */
    static void lay(Graphics2D g2, GroundPainter.Layout layout, BoardMood mood) {
        float share = mood.darkness().share();
        Opening opening = mood.groundOpened() ? GroundPainter.opened(layout, share) : new Opening.Kept();
        switch (opening) {
            case Opening.Washed _ -> GroundPainter.paintWashed(g2, layout);
            case Opening.Torn _, Opening.Kept _ -> {
            }
        }
        if (share == 0f) {
            return;
        }
        int floor = layout.ground().floorRgb();
        Color black = new Color(Math.round((floor >> 16 & 0xFF) * HUE_LEFT), Math.round((floor >> 8 & 0xFF) * HUE_LEFT),
                Math.round((floor & 0xFF) * HUE_LEFT));
        g2.setColor(ColorAlpha.withAlpha(black, Math.round(255 * BLACKEST * share * (1.5f - 0.5f * share))));
        g2.fillRect(0, 0, layout.width() + 1, layout.height() + 1);
        switch (opening) {
            case Opening.Torn(Shape lines, double mouth) -> GroundTears.paint(g2, layout, lines, mouth, share);
            case Opening.Washed _, Opening.Kept _ -> {
            }
        }
    }
}
