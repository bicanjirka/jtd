package td.ui.control;

import td.key.Key;

import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The game's keys besides a tower's ({@code TowerFactory.Type.placementKey}) and an upgrade's
 * (a tier's letter, {@link #singlesKey}): what the frame runs on a key press, and the label the control it presses shows on its
 * chip, from one place so the two never drift apart. A key may answer to more than one code; its chip names the first.
 */
public enum GameKey {
    PAUSE("Space", KeyEvent.VK_SPACE, KeyEvent.VK_P),
    PLAY("H", KeyEvent.VK_H),
    FAST("J", KeyEvent.VK_J),
    SUPER_FAST("K", KeyEvent.VK_K),
    SELL("Del", KeyEvent.VK_DELETE),
    MENU("M", KeyEvent.VK_M),
    RESTART("Z", KeyEvent.VK_Z),
    RESTART_LEVEL("X", KeyEvent.VK_X),
    CONFIRM("↵", KeyEvent.VK_ENTER),
    CANCEL("Esc", KeyEvent.VK_ESCAPE),
    NUMBERS("N", KeyEvent.VK_N),
    BOARD_READOUTS("B", KeyEvent.VK_B),
    SOUND("V", KeyEvent.VK_V);

    private final String chip;
    private final int[] keyCodes;

    GameKey(String chip, int... keyCodes) {
        this.chip = chip;
        this.keyCodes = keyCodes.clone();
    }

    /** The letter, as its chip shows it, that buys tier {@code tier}'s singles for the selected tower. */
    public static char singlesKey(int tier) {
        return Character.toUpperCase(Key.singlesKey(tier));
    }

    /** The key a key press with this code means, if any. */
    public static Optional<GameKey> of(int keyCode) {
        return Arrays.stream(values()).filter(key -> key.answersTo(keyCode)).findFirst();
    }

    /** Whether a key press with this code means this key. */
    public boolean answersTo(int keyCode) {
        return Arrays.stream(this.keyCodes).anyMatch(code -> code == keyCode);
    }

    /** The code of each key press that means this key. */
    IntStream keyCodes() {
        return Arrays.stream(this.keyCodes);
    }

    public String chip() {
        return this.chip;
    }

    /** The game's key this one is, for what it means. */
    public Key key() {
        return switch (this) {
            case PAUSE -> Key.PAUSE;
            case PLAY -> Key.PLAY;
            case FAST -> Key.FAST;
            case SUPER_FAST -> Key.SUPER_FAST;
            case SELL -> Key.SELL;
            case MENU -> Key.MENU;
            case RESTART -> Key.RESTART;
            case RESTART_LEVEL -> Key.RESTART_LEVEL;
            case CONFIRM -> Key.CONFIRM;
            case CANCEL -> Key.CANCEL;
            case NUMBERS -> Key.NUMBERS;
            case BOARD_READOUTS -> Key.BOARD_READOUTS;
            case SOUND -> Key.SOUND;
        };
    }
}
