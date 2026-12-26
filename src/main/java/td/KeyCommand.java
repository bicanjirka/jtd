package td;

import td.key.Phase;
import td.tower.TowerFactory;
import td.util.TickSpeed;

/** What a key asks the window to do, as {@link KeyInterpreter} reads it; the window runs it. */
sealed interface KeyCommand {

    /** The commands that carry nothing but what they are. */
    enum Act implements KeyCommand {
        /** Not the game's: the key goes on to whatever else listens for it. */
        PASS,
        /** Used up, with nothing to do. */
        SWALLOW,
        RETURN_TO_MENU,
        RESTART_WAVE,
        RESTART_LEVEL,
        CANCEL_PLACING,
        /** Puts the spell in hand down. */
        CANCEL_AIM,
        /** Pause, or play on if there is nothing to pause: the transport decides which. */
        PAUSE,
        /** The results of a won level, without the rest of its ending. */
        SKIP_ENDING,
        /** Lifts the results sheet off the board, or brings it back. */
        TOGGLE_RESULTS,
        SELL_SELECTED,
        /** The settings with the ways out of the level: only a press with nothing to cancel. */
        TOGGLE_SETTINGS,
        TOGGLE_DEV_PANEL,
        TOGGLE_WAVE_PANEL,
        SHOW_DEV_CHIPS,
        HIDE_DEV_CHIPS,
        /** The dev panel's own shortcuts may use the key; it is used up only if one does. */
        OFFER_TO_DEV_PANEL,
        /** Off, Auto and All, and round again. */
        CYCLE_DAMAGE_NUMBERS,
        /** The board readouts' next mode: what is drawn, never what the game decides. */
        CYCLE_READOUTS,
        /** Heard or not: like what is drawn, never what the game decides. */
        TOGGLE_SOUND
    }

    /** On the menu: the level the typed key names, if it names one. */
    record StartLevel(char key) implements KeyCommand {
    }

    /** Buy tier {@code tier}'s singles for the selected tower. */
    record BuySingles(int tier) implements KeyCommand {
    }

    /** Start placing a tower of {@code type}. */
    record PlaceTower(TowerFactory.Type type) implements KeyCommand {
    }

    /** Spell key {@code digit} went down or came up. */
    record SpellKey(int digit, Phase phase) implements KeyCommand {
    }

    /** Play at {@code speed}, sending the next wave if one is ready. */
    record Play(TickSpeed speed) implements KeyCommand {
    }
}
