package td;

import td.key.Key;
import td.key.Modifiers;
import td.key.Phase;
import td.key.Shortcut;
import td.tower.TowerFactory;
import td.util.TickSpeed;

import java.util.OptionalInt;

/**
 * What a key means in the state play is in: the window reads the key and the state, and runs the {@link KeyCommand}
 * this returns. A function of values, so every key in every state can be tried without a window.
 */
final class KeyInterpreter {

    private KeyInterpreter() {
    }

    /**
     * A character typed in the window: a tower's key, a tier's letter, or on the menu a level's digit. An Alt or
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
        OptionalInt tier = Key.singlesTier(key);
        if (tier.isPresent()) {
            return new KeyCommand.BuySingles(tier.getAsInt());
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
            case CANCEL -> context.aiming() ? KeyCommand.Act.CANCEL_AIM : switch (context.level()) {
                case WON, LOST -> KeyCommand.Act.TOGGLE_RESULTS;
                case PLAYING, ENDING, NONE -> context.placing() ? KeyCommand.Act.CANCEL_PLACING : KeyCommand.Act.PASS;
            };
            case CONFIRM -> KeyCommand.Act.PASS;
            case NUMBERS -> KeyCommand.Act.CYCLE_DAMAGE_NUMBERS;
            case BOARD_READOUTS -> KeyCommand.Act.CYCLE_READOUTS;
            case SOUND -> KeyCommand.Act.TOGGLE_SOUND;
            case SELL -> context.level() == KeyContext.Level.PLAYING ? KeyCommand.Act.SELL_SELECTED : KeyCommand.Act.PASS;
            case PAUSE, PLAY, FAST, SUPER_FAST -> switch (context.level()) {
                case PLAYING, LOST -> playKey(key);
                case ENDING -> key == Key.PAUSE ? KeyCommand.Act.SKIP_ENDING : KeyCommand.Act.PASS;
                case WON, NONE -> KeyCommand.Act.PASS;
            };
        };
    }

    /**
     * A spell's key: it goes down only in a level in play, with no modifier held and no question open. It always comes
     * up, so a key let go after the level ended leaves no spell in hand.
     */
    static KeyCommand spell(int digit, Phase phase, Modifiers modifiers, KeyContext context) {
        if (phase == Phase.RELEASED) {
            return new KeyCommand.SpellKey(digit, phase);
        }
        if (phase != Phase.PRESSED || modifiers.alt() || modifiers.ctrl() || modifiers.meta() || context.menuShowing()
                || context.level() != KeyContext.Level.PLAYING || context.questionOpen()) {
            return KeyCommand.Act.PASS;
        }
        return new KeyCommand.SpellKey(digit, phase);
    }

    private static KeyCommand playKey(Key key) {
        return switch (key) {
            case PAUSE -> KeyCommand.Act.PAUSE;
            case PLAY -> new KeyCommand.Play(TickSpeed.NORMAL);
            case FAST -> new KeyCommand.Play(TickSpeed.FAST);
            case SUPER_FAST -> new KeyCommand.Play(TickSpeed.SUPER_FAST);
            case SELL, MENU, RESTART, RESTART_LEVEL, CONFIRM, CANCEL, NUMBERS, BOARD_READOUTS, SOUND -> KeyCommand.Act.PASS;
        };
    }

    /**
     * Which of the developer's keys can mean anything.
     *
     * @param on         whether the player has Dev on
     * @param panelShows whether the dev panel is on screen
     */
    record DevKeys(boolean on, boolean panelShows) {
    }

    /**
     * A key anywhere in the focused window, before the component with the focus sees it: with Dev on the chords of the dev
     * panel and the wave panel, and the dev panel's own shortcuts while it shows; with Dev off nothing. While it shows, Alt alone reveals its chips for as long as it is
     * held; the Alt press and release are used up, so the platform's own Alt handling never takes the focus from a
     * field or the board.
     */
    static KeyCommand shortcut(Shortcut key, Phase phase, boolean windowFocused, DevKeys dev) {
        if (!windowFocused || !dev.on()) {
            return KeyCommand.Act.PASS;
        }
        if (key == Shortcut.ALT && dev.panelShows()) {
            return switch (phase) {
                case PRESSED -> KeyCommand.Act.SHOW_DEV_CHIPS;
                case RELEASED -> KeyCommand.Act.HIDE_DEV_CHIPS;
                case TYPED -> KeyCommand.Act.SWALLOW;
            };
        }
        if (phase != Phase.PRESSED) {
            return KeyCommand.Act.PASS;
        }
        return switch (key) {
            case DEV_PANEL -> KeyCommand.Act.TOGGLE_DEV_PANEL;
            case WAVE_PANEL -> KeyCommand.Act.TOGGLE_WAVE_PANEL;
            case ALT, OTHER -> KeyCommand.Act.OFFER_TO_DEV_PANEL;
        };
    }
}
