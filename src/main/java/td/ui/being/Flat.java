package td.ui.being;

import java.awt.Color;

/** The being's outline filled in one flat colour {@code rgb}, laid over it or in its place. */
public record Flat(int rgb) implements Coat {

    /** An outline filled with {@code color}. */
    public static Flat of(Color color) {
        return new Flat(color.getRGB() & 0xffffff);
    }

    @Override
    public float reach() {
        return 0f;
    }
}
