package td.ui.control;

import java.awt.Color;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * What a control shows besides its text or icon: its key chip, and for a tile the accent its border and chip take.
 * A control with no accent is a button, square and neutral; one with an accent is a tile, something to buy or pick,
 * with rounded corners, drawn as an upgrade node is ({@link BuyTileLook}), its price on a tag on its bottom edge. A
 * dimmed tile is one the player can't afford now.
 *
 * @param chip    the key's label on the chip, empty for no chip
 * @param overlay whether the chip shows only for a moment (the dev panel's, while Alt is held), drawn over the face
 *                without the control making room for it, so nothing moves when it comes and goes
 * @param accent  a tile's colour; empty for a button
 * @param dimmed  whether a tile's border and chip are dimmed
 * @param selectedColor a selected button's fill and border; empty for the plain text colour
 * @param price   a tile's price, on its tag; empty for none
 */
public record ControlFace(String chip, boolean overlay, Optional<Color> accent, boolean dimmed, Optional<Color> selectedColor,
                   OptionalInt price) {

    public static ControlFace button() {
        return new ControlFace("", false, Optional.empty(), false, Optional.empty(), OptionalInt.empty());
    }

    public static ControlFace tile(Color accent) {
        return new ControlFace("", false, Optional.of(accent), false, Optional.empty(), OptionalInt.empty());
    }

    /** A chip the control always shows and makes room for. */
    public ControlFace withChip(String label) {
        return new ControlFace(label, false, this.accent, this.dimmed, this.selectedColor, this.price);
    }

    /** A chip drawn over the face for a moment; empty takes it away. */
    public ControlFace withOverlayChip(String label) {
        return new ControlFace(label, true, this.accent, this.dimmed, this.selectedColor, this.price);
    }

    public ControlFace withDimmed(boolean dim) {
        return new ControlFace(this.chip, this.overlay, this.accent, dim, this.selectedColor, this.price);
    }

    public ControlFace withSelectedColor(Color color) {
        return new ControlFace(this.chip, this.overlay, this.accent, this.dimmed, Optional.of(color), this.price);
    }

    public ControlFace withPrice(int credits) {
        return new ControlFace(this.chip, this.overlay, this.accent, this.dimmed, this.selectedColor,
                OptionalInt.of(credits));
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
