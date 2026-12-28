package td.ui.paint;

import java.awt.Color;

/** What burns under a rift's crust, and out of it where a breach opens it: while its boss may still come, and once it has been taken back. */
public final class RiftLights {

    public static final Color VIOLET = new Color(0xA46BFF);
    public static final Color HAUNTED = new Color(0x6FCB95);
    /** The same out of a breach: louder than the ground it breaks. */
    private static final Color BREACH_VIOLET = new Color(0xA05AE6);
    private static final Color BREACH_HAUNTED = new Color(0x4FE3A0);
    /** What the one passes through on its way to the other: straight across would be grey. */
    private static final Color BETWEEN = new Color(0x4C93CF);

    private RiftLights() {
    }

    /** What burns out of a breach in a ground that is {@code opened}, or is not yet. */
    public static Color breach(boolean opened) {
        return opened ? BREACH_HAUNTED : BREACH_VIOLET;
    }

    /** {@code from}, a violet, {@code turned} of the way to {@link #HAUNTED}. */
    public static Color turned(Color from, double turned) {
        return turned < 0.5 ? Tones.toward(from, BETWEEN, (float) (2 * turned)) : Tones.toward(BETWEEN, HAUNTED, (float) (2 * turned - 1));
    }
}
