package td.ui;

import java.awt.Color;

/** A board colour made see-through: the painters' one way to fade a tone. */
final class ColorAlpha {

    private ColorAlpha() {
    }

    /** {@code base} at {@code alpha} out of 255, clamped. */
    static Color withAlpha(Color base, int alpha) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.clamp(alpha, 0, 255));
    }

    /** Multiplies {@code base}'s alpha by {@code factor}, clamped, so fades compose. */
    static Color scaleAlpha(Color base, float factor) {
        return withAlpha(base, Math.round(base.getAlpha() * factor));
    }
}
