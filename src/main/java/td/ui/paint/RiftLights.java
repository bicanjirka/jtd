package td.ui.paint;

import java.awt.Color;

/** What burns under a rift's crust: while its boss may still come, and once it has been taken back. */
public final class RiftLights {

    public static final Color VIOLET = new Color(0xA46BFF);
    public static final Color HAUNTED = new Color(0x6FCB95);
    /** What the one passes through on its way to the other: straight across would be grey. */
    private static final Color BETWEEN = new Color(0x4C93CF);

    private RiftLights() {
    }

    /** {@code from}, a violet, {@code turned} of the way to {@link #HAUNTED}. */
    public static Color turned(Color from, double turned) {
        return turned < 0.5 ? Tones.toward(from, BETWEEN, (float) (2 * turned)) : Tones.toward(BETWEEN, HAUNTED, (float) (2 * turned - 1));
    }
}
