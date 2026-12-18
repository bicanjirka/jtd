package td.ui.number;

import td.ui.paint.MarkerLooks;
import td.ui.paint.RoleColors;
import td.ui.paint.Symbols;
import td.ui.render.DamageNumberDraw;
import td.ui.render.MarkerLook;
import td.ui.render.NumberSize;
import td.ui.render.Palette;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Paints a damage number from the game's own digits, at a fixed advance, so a counting counter stands still. Its
 * size is a share of the cell, never under its least height on screen.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class DamageNumberPainter {

    private static final Color PHYSICAL = RoleColors.colorFor(Palette.DAMAGE_PHYSICAL);
    private static final Color MAGIC = RoleColors.colorFor(Palette.DAMAGE_MAGIC);
    private static final Color SHIELD = MarkerLooks.color(MarkerLook.SHIELD);

    private DamageNumberPainter() {
    }

    /** Paints {@code number} on a board whose cells are {@code cell} board pixels. */
    public static void paint(Graphics2D g2, DamageNumberDraw number, int cell) {
        float height = height(number, cell, Symbols.zoomOf(g2));
        Color color = switch (number.tint()) {
            case PHYSICAL -> PHYSICAL;
            case MAGIC -> MAGIC;
            case SHIELD -> SHIELD;
        };
        boolean heavy = number.size() == NumberSize.LARGE;
        int count = DamageNumberDraw.characters(number.value(), number.lethal());
        float advance = DamageNumberDraw.ADVANCE * height;
        float left = number.x() - count * advance / 2;
        if (number.lethal()) {
            for (int i = 0; i < count; i++) {
                Symbols.letter(g2, DamageNumberDraw.LETHAL.charAt(i), color, heavy, left + (i + 0.5f) * advance,
                        number.y(), height, number.alpha());
            }
            return;
        }
        int rest = Math.abs(number.value());
        for (int i = count - 1; i >= 0; i--) {
            Symbols.digit(g2, rest % 10, color, heavy, left + (i + 0.5f) * advance, number.y(), height,
                    number.alpha());
            rest /= 10;
        }
    }

    /** A regular number's digit height in board pixels at {@code zoom} device pixels per board pixel. */
    static float baseHeight(DamageNumberDraw number, int cell, double zoom) {
        return Math.max((float) (number.leastPixels() / zoom), number.heightCells() * cell);
    }

    /**
     * {@code number}'s digit height in board pixels at {@code zoom}: a crit's larger, a shield's smaller but never under
     * the least height on screen.
     */
    static float height(DamageNumberDraw number, int cell, double zoom) {
        float base = baseHeight(number, cell, zoom);
        return switch (number.size()) {
            case LARGE -> base * NumberSize.LARGE.scale();
            case REGULAR -> base;
            case SMALL -> Math.max((float) (number.leastPixels() / zoom), base * NumberSize.SMALL.scale());
        };
    }
}
