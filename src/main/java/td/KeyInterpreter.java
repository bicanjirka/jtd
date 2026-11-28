package td;

import td.tower.TowerFactory;
import td.util.TickSpeed;

/**
 * What a key means in the state play is in: the window reads the key and the state, and runs the {@link KeyCommand}
 * this returns. A function of values, so every key in every state can be tried without a window.
 */
final class KeyInterpreter {

    /** The game's own keys, as the window names them once it has read the key's code. */
    enum Key {
        PAUSE,
        PLAY,
        FAST,
        SUPER_FAST,
        SELL,
        MENU,
        RESTART,
        CONFIRM,
        CANCEL
    }

    /** A key seen before any component takes it, for the shortcuts that work wherever the focus is. */
    enum Shortcut {
        ALT,
        /** The chord that opens and closes the dev panel. */
        DEV_PANEL,
        OTHER
    }

    enum Phase {
        PRESSED,
        RELEASED,
        TYPED
    }

    /** The modifiers held down as the key arrived. */
    record Modifiers(boolean alt, boolean ctrl, boolean meta) {
    }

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
     * One of the game's keys pressed in the window; the menu key, the restart key and Esc still work once the level is
     * over. None works behind an open question, which pauses the game for as long as it is open.
     */
    static KeyCommand pressed(Key key, Modifiers modifiers, KeyContext context) {
        if (modifiers.alt() || modifiers.ctrl() || modifiers.meta() || context.level() == KeyContext.Level.NONE
                || context.questionOpen()) {
            return KeyCommand.Act.PASS;
        }
        return switch (key) {
            case MENU -> KeyCommand.Act.RETURN_TO_MENU;
            case RESTART -> KeyCommand.Act.RESTART_WAVE;
            case CANCEL -> context.placing() ? KeyCommand.Act.CANCEL_PLACING : KeyCommand.Act.PASS;
            case CONFIRM -> KeyCommand.Act.PASS;
            case PAUSE, PLAY, FAST, SUPER_FAST, SELL ->
                    context.level() == KeyContext.Level.OVER ? KeyCommand.Act.PASS : playKey(key);
        };
    }

    private static KeyCommand playKey(Key key) {
        return switch (key) {
            case PAUSE -> KeyCommand.Act.PAUSE;
            case PLAY -> new KeyCommand.Play(TickSpeed.NORMAL);
            case FAST -> new KeyCommand.Play(TickSpeed.FAST);
            case SUPER_FAST -> new KeyCommand.Play(TickSpeed.SUPER_FAST);
            case SELL -> KeyCommand.Act.SELL_SELECTED;
            case MENU, RESTART, CONFIRM, CANCEL -> KeyCommand.Act.PASS;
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
