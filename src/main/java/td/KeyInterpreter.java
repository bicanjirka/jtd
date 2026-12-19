package td;

import td.key.Key;
import td.key.Modifiers;
import td.key.Phase;
import td.key.Shortcut;
import td.tower.TowerFactory;
import td.util.TickSpeed;

/**
 * What a key means in the state play is in: the window reads the key and the state, and runs the {@link KeyCommand}
 * this returns. A function of values, so every key in every state can be tried without a window.
 */
final class KeyInterpreter {

    private KeyInterpreter() {
    }

    /**
     * A character typed in the window: a tower's key, an upgrade's digit, or on the menu a level's digit. An Alt or
     * Ctrl chord also types its letter; that letter is not a bare shortcut.
     */
    static KeyCommand typed(char key, Modifiers modifiers, KeyContext context) {
        if (modifiers.alt() || modifiers.ctrl()) {
            return KeyCommand.Act.PASS;
        }
        if (context.menuShowing()) {
            return new KeyCommand.StartLevel(key);
        }
        if (context.level() != KeyContext.Level.PLAYING) {
            return KeyCommand.Act.PASS;
        }
        // A digit buys a tier's singles for the selected tower; no placement key is a digit.
        if (key >= '0' && key <= '9') {
            return new KeyCommand.BuySingles(key - '0');
        }
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            if (type.placementKey == key) {
                return new KeyCommand.PlaceTower(type);
            }
        }
        return KeyCommand.Act.PASS;
    }

    /**
     * One of the game's keys pressed in the window. Once the level is over nothing more is sold, and the keys of the
     * game's speed work as its buttons do: on in a lost level, not in a won one, where Space brings the results. Only then
     * does a key restart the level, which in play would throw the game away unasked, or lift the results. None works
     * behind an open question, which pauses the game for as long as it is open.
     */
    static KeyCommand pressed(Key key, Modifiers modifiers, KeyContext context) {
        if (modifiers.alt() || modifiers.ctrl() || modifiers.meta() || context.level() == KeyContext.Level.NONE
                || context.questionOpen()) {
            return KeyCommand.Act.PASS;
        }
        return switch (key) {
            case MENU -> KeyCommand.Act.RETURN_TO_MENU;
            case RESTART -> KeyCommand.Act.RESTART_WAVE;
            case RESTART_LEVEL -> switch (context.level()) {
                case ENDING, WON, LOST -> KeyCommand.Act.RESTART_LEVEL;
                case PLAYING, NONE -> KeyCommand.Act.PASS;
            };
            case CANCEL -> switch (context.level()) {
                case WON, LOST -> KeyCommand.Act.TOGGLE_RESULTS;
                case PLAYING, ENDING, NONE -> context.placing() ? KeyCommand.Act.CANCEL_PLACING : KeyCommand.Act.PASS;
            };
            case CONFIRM -> KeyCommand.Act.PASS;
            case NUMBERS -> KeyCommand.Act.CYCLE_DAMAGE_NUMBERS;
            case BOARD_READOUTS -> KeyCommand.Act.CYCLE_READOUTS;
            case SELL -> context.level() == KeyContext.Level.PLAYING ? KeyCommand.Act.SELL_SELECTED : KeyCommand.Act.PASS;
            case PAUSE, PLAY, FAST, SUPER_FAST -> switch (context.level()) {
                case PLAYING, LOST -> playKey(key);
                case ENDING -> key == Key.PAUSE ? KeyCommand.Act.SKIP_ENDING : KeyCommand.Act.PASS;
                case WON, NONE -> KeyCommand.Act.PASS;
            };
        };
    }

    private static KeyCommand playKey(Key key) {
        return switch (key) {
            case PAUSE -> KeyCommand.Act.PAUSE;
            case PLAY -> new KeyCommand.Play(TickSpeed.NORMAL);
            case FAST -> new KeyCommand.Play(TickSpeed.FAST);
            case SUPER_FAST -> new KeyCommand.Play(TickSpeed.SUPER_FAST);
            case SELL, MENU, RESTART, RESTART_LEVEL, CONFIRM, CANCEL, NUMBERS, BOARD_READOUTS -> KeyCommand.Act.PASS;
        };
    }

    /**
     * A key anywhere in the focused window, before the component with the focus sees it: the dev panel's chord, and
     * the dev panel's own shortcuts while it shows. While it shows, Alt alone reveals its chips for as long as it is
     * held; the Alt press and release are used up, so the platform's own Alt handling never takes the focus from a
     * field or the board.
     */
    static KeyCommand shortcut(Shortcut key, Phase phase, boolean windowFocused, boolean devPanelShowing) {
        if (!windowFocused) {
            return KeyCommand.Act.PASS;
        }
        if (key == Shortcut.ALT && devPanelShowing) {
            return switch (phase) {
                case PRESSED -> KeyCommand.Act.SHOW_DEV_CHIPS;
                case RELEASED -> KeyCommand.Act.HIDE_DEV_CHIPS;
                case TYPED -> KeyCommand.Act.SWALLOW;
            };
        }
        if (phase != Phase.PRESSED) {
            return KeyCommand.Act.PASS;
        }
        return key == Shortcut.DEV_PANEL ? KeyCommand.Act.TOGGLE_DEV_PANEL : KeyCommand.Act.OFFER_TO_DEV_PANEL;
    }
}
