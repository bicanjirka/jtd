package td.ui.control;

import java.awt.Color;
import java.util.Optional;

/**
 * What a control shows besides its text or icon: its key chip, and for a tile the accent its border and chip take.
 * A control with no accent is a button, neutral; one with an accent is a tile, something to buy or pick,
 * with rounded corners, drawn as an upgrade node is ({@link BuyTileLook}), its price or a count on a tag on its bottom
 * edge. A dimmed tile is one the player can't afford, or use, now.
 *
 * @param chip    the key's label on the chip, empty for no chip
 * @param overlay whether the chip shows only for a moment (the dev panel's, while Alt is held), drawn over the face
 *                without the control making room for it, so nothing moves when it comes and goes
 * @param accent  a tile's colour; empty for a button
 * @param dimmed  whether a tile's border and chip are dimmed
 * @param selectedColor a selected button's fill and border; empty for the plain text colour
 * @param tag     what a tile's tag shows, its price or a count; empty for no tag
 * @param countdown what a tile that waits shows where its tag would hang; empty for one that doesn't wait
 * @param emphasis what sets a button apart while it is not selected
 */
public record ControlFace(String chip, boolean overlay, Optional<Color> accent, boolean dimmed, Optional<Color> selectedColor,
                   Optional<TileTag> tag, Optional<TileCountdown> countdown, Emphasis emphasis) {

    /** What sets a button that is not selected apart from its neighbours. */
    public enum Emphasis {
        NONE,
        /** The game waits for its press: a strong border in the plain text colour, with no fill, since nothing is chosen. */
        AWAITED,
        /** The choice that holds once that press comes: a short line of its selected colour along its foot. */
        HELD
    }

    public static ControlFace button() {
        return new ControlFace("", false, Optional.empty(), false, Optional.empty(), Optional.empty(), Optional.empty(),
                Emphasis.NONE);
    }

    public static ControlFace tile(Color accent) {
        return new ControlFace("", false, Optional.of(accent), false, Optional.empty(), Optional.empty(), Optional.empty(),
                Emphasis.NONE);
    }

    /** A chip the control always shows and makes room for. */
    public ControlFace withChip(String label) {
        return new ControlFace(label, false, this.accent, this.dimmed, this.selectedColor, this.tag, this.countdown,
                this.emphasis);
    }

    /** A chip drawn over the face for a moment; empty takes it away. */
    public ControlFace withOverlayChip(String label) {
        return new ControlFace(label, true, this.accent, this.dimmed, this.selectedColor, this.tag, this.countdown,
                this.emphasis);
    }

    public ControlFace withDimmed(boolean dim) {
        return new ControlFace(this.chip, this.overlay, this.accent, dim, this.selectedColor, this.tag, this.countdown,
                this.emphasis);
    }

    public ControlFace withSelectedColor(Color color) {
        return new ControlFace(this.chip, this.overlay, this.accent, this.dimmed, Optional.of(color), this.tag, this.countdown,
                this.emphasis);
    }

    public ControlFace withPrice(int credits) {
        return this.withTag(TileTag.ofPrice(credits));
    }

    public ControlFace withTag(TileTag shown) {
        return new ControlFace(this.chip, this.overlay, this.accent, this.dimmed, this.selectedColor,
                Optional.of(shown), Optional.empty(), this.emphasis);
    }

    /** The countdown of a tile that waits, in place of its tag. */
    public ControlFace withCountdown(TileCountdown shown) {
        return new ControlFace(this.chip, this.overlay, this.accent, this.dimmed, this.selectedColor,
                Optional.empty(), Optional.of(shown), this.emphasis);
    }

    public ControlFace withEmphasis(Emphasis shown) {
        return new ControlFace(this.chip, this.overlay, this.accent, this.dimmed, this.selectedColor, this.tag, this.countdown,
                shown);
    }

    /** Whether the control widens to fit its chip beside its text. */
    boolean makesRoomForChip() {
        return this.hasChip() && !this.overlay && !this.isTile();
    }

    /** Whether a control changing from {@code before} to this face changes its preferred width. */
    boolean widthDiffersFrom(ControlFace before) {
        return this.makesRoomForChip() != before.makesRoomForChip()
                || (this.makesRoomForChip() && !this.chip.equals(before.chip));
    }

    boolean isTile() {
        return this.accent.isPresent();
    }

    public boolean hasChip() {
        return !this.chip.isEmpty();
    }
}
