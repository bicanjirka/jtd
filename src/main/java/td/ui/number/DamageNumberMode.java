package td.ui.number;

import java.util.Locale;
import java.util.Optional;

/** How many damage numbers the board shows: none, those the density rule admits, or every one up to the ceiling. */
public enum DamageNumberMode {
    OFF("off"),
    AUTO("auto"),
    ALL("all");

    private final String word;

    DamageNumberMode(String word) {
        this.word = word;
    }

    /** The word it is kept and typed as. */
    public String word() {
        return this.word;
    }

    /** The mode the button and its key switch to from this one. */
    public DamageNumberMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    /** The mode {@code word} names, whatever its case and surrounding blanks. */
    public static Optional<DamageNumberMode> named(String word) {
        String wanted = word.trim().toLowerCase(Locale.ROOT);
        for (DamageNumberMode mode : values()) {
            if (mode.word.equals(wanted)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
