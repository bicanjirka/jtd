package td.ui.hud;

import java.util.Arrays;
import java.util.Optional;

/** Whether the developer's panels are there. */
public enum DevMode {
    OFF("off"),
    ON("on");

    private final String word;

    DevMode(String word) {
        this.word = word;
    }

    /** The word it is kept as. */
    public String word() {
        return this.word;
    }

    static Optional<DevMode> named(String word) {
        return Arrays.stream(values()).filter(mode -> mode.word.equals(word)).findFirst();
    }
}
