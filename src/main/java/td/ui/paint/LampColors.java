package td.ui.paint;

import td.path.PathColor;

/** The colours of the lamps that signal, as a frame builder may name them too. */
public final class LampColors {

    private LampColors() {
    }

    /** The colour of the light of {@code lamp}, or of the host's own. */
    public static PathColor of(int lamp) {
        return switch (lamp) {
            case 0 -> PathColor.of(0xB2, 0x7C, 0xFF);
            case 1 -> PathColor.of(0x5C, 0xE8, 0x86);
            case 2 -> PathColor.of(0x6F, 0xC8, 0xFF);
            case 3 -> PathColor.of(0xFF, 0xB0, 0x3A);
            default -> PathColor.of(0xFF, 0xF0, 0xCC);
        };
    }
}
