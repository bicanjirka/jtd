package td.ui.render;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Which readouts the board draws: the belts before the enemies' feet and the gauges at the towers'. A setting of what
 * is drawn only; the Info pane and the game's decisions are the same in every mode.
 */
public enum BoardReadouts {
    /** Every enemy's belt and every tower's gauge. */
    ON("on"),
    /** Only the selected enemy's belt and the selected tower's gauge. */
    SELECTED_ONLY("selected"),
    /** No belt and no gauge. */
    OFF("off");

    private final String word;

    BoardReadouts(String word) {
        this.word = word;
    }

    /** Whether the readout of an enemy or a tower shows, {@code selected} whether the player has it selected. */
    public boolean shows(boolean selected) {
        return switch (this) {
            case ON -> true;
            case SELECTED_ONLY -> selected;
            case OFF -> false;
        };
    }

    /** The word it is kept as. */
    public String word() {
        return this.word;
    }

    /** The mode {@code word} names, whatever its case and surrounding blanks. */
    public static Optional<BoardReadouts> named(String word) {
        String wanted = word.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(mode -> mode.word.equals(wanted)).findFirst();
    }
}
