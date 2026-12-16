package td.ui.paint;

import java.awt.Color;

/** A board colour made see-through: the painters' one way to fade a tone. */
public final class ColorAlpha {

    private ColorAlpha() {
    }

    /** {@code base} at {@code alpha} out of 255, clamped. */
    public static Color withAlpha(Color base, int alpha) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.clamp(alpha, 0, 255));
    }

    /** {@code base} at the share {@code alpha} of what is opaque, clamped to 0 to 1. */
    public static Color faded(Color base, double alpha) {
        return withAlpha(base, (int) Math.round(Math.clamp(alpha, 0.0, 1.0) * 255));
    }

    /** Multiplies {@code base}'s alpha by {@code factor}, clamped, so fades compose. */
    public static Color scaleAlpha(Color base, float factor) {
        return withAlpha(base, Math.round(base.getAlpha() * factor));
    }
}
