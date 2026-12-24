package td.ui.hud;

import td.ui.paint.MarkerLooks;
import td.ui.paint.Symbols;
import td.ui.render.MarkerLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;

/**
 * The pointer over the board while a spell is in hand: a crosshair, and where the spell may not be cast an X in the
 * problem's red. The system's own pointer, so it never trails the hand as a picture on the board would.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimCursor {

    /** Of a pointer 32 pixels wide: where each arm starts and ends from the middle, and how thick it is. */
    private static final int ARM_IN = 5;
    private static final int ARM_OUT = 13;
    private static final int THICK = 2;
    private static final int DRAWN_AT = 32;

    private final Cursor open = cursor("aim", MarkerLooks.color(MarkerLook.AIM), false);
    private final Cursor blocked = cursor("aim blocked", MarkerLooks.color(MarkerLook.BLOCKED), true);

    Cursor of(boolean isBlocked) {
        return isBlocked ? this.blocked : this.open;
    }

    private static Cursor cursor(String name, Color ink, boolean crossed) {
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        Dimension size = toolkit.getBestCursorSize(DRAWN_AT, DRAWN_AT);
        if (size.width <= 0 || size.height <= 0) {
            return Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR);
        }
        int side = Math.min(size.width, size.height);
        BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        // A system pointer may have no half-clear pixels, so nothing is smoothed.
        draw(g2, side / DRAWN_AT, side / 2, Symbols.EDGE, 1, crossed);
        draw(g2, side / DRAWN_AT, side / 2, ink, 0, crossed);
        g2.dispose();
        return toolkit.createCustomCursor(image, new Point(side / 2, side / 2), name);
    }

    /** The four arms and the dot round the middle, each {@code grown} larger on every side. */
    private static void draw(Graphics2D g2, int unit, int middle, Color ink, int grown, boolean crossed) {
        g2.setColor(ink);
        int times = Math.max(1, unit);
        for (int along = ARM_IN; along < ARM_OUT; along++) {
            for (int side = -1; side <= 1; side += 2) {
                int reach = side * along * times;
                if (crossed) {
                    dot(g2, middle + reach * 3 / 4, middle + reach * 3 / 4, times, grown);
                    dot(g2, middle + reach * 3 / 4, middle - reach * 3 / 4, times, grown);
                } else {
                    dot(g2, middle + reach, middle, times, grown);
                    dot(g2, middle, middle + reach, times, grown);
                }
            }
        }
        if (!crossed) {
            dot(g2, middle, middle, times, grown);
        }
    }

    private static void dot(Graphics2D g2, int x, int y, int times, int grown) {
        int side = (THICK + 2 * grown) * times;
        g2.fillRect(x - side / 2, y - side / 2, side, side);
    }
}
