package td.key;

import java.util.OptionalInt;

/** The game's own keys, as the window names them once it has read the key's code. */
public enum Key {
    PAUSE,
    PLAY,
    FAST,
    SUPER_FAST,
    SELL,
    MENU,
    RESTART,
    RESTART_LEVEL,
    CONFIRM,
    CANCEL,
    NUMBERS,
    BOARD_READOUTS,
    SOUND;

    /** The letters that buy tier 0 to IV's singles for the selected tower, in tier order. */
    private static final String SINGLES = "asdfg";

    /** The letter that buys tier {@code tier}'s singles. */
    public static char singlesKey(int tier) {
        return SINGLES.charAt(tier);
    }

    /** The tier whose singles a typed character buys, if it is one of their letters. */
    public static OptionalInt singlesTier(char typed) {
        int tier = SINGLES.indexOf(Character.toLowerCase(typed));
        return tier < 0 ? OptionalInt.empty() : OptionalInt.of(tier);
    }
}
