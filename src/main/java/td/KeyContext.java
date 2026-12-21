package td;

/**
 * Where play stands as a key reaches the window, as far as what the key means depends on it.
 *
 * @param menuShowing  the level select is on screen
 * @param level        whether a level is loaded, and if so whether and how it is over
 * @param questionOpen a question over the board waits for an answer
 * @param placing      a tower is being placed
 * @param aiming       a spell is in the player's hand
 */
record KeyContext(boolean menuShowing, Level level, boolean questionOpen, boolean placing, boolean aiming) {

    /** Where play stands with no spell in hand. */
    static KeyContext of(boolean menuShowing, Level level, boolean questionOpen, boolean placing) {
        return new KeyContext(menuShowing, level, questionOpen, placing, false);
    }

    KeyContext withAiming(boolean inHand) {
        return new KeyContext(this.menuShowing, this.level, this.questionOpen, this.placing, inHand);
    }

    enum Level {
        NONE,
        PLAYING,
        /** Won, and playing on until its results come. */
        ENDING,
        /** Won, with its results told: the board plays on at its own speed. */
        WON,
        /** Lost: the board may play on at any speed, but nothing changes the outcome. */
        LOST
    }
}
