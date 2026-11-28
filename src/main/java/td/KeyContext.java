package td;

/**
 * Where play stands as a key reaches the window, as far as what the key means depends on it.
 *
 * @param menuShowing  the level select is on screen
 * @param level        whether a level is loaded, and if so whether it is over
 * @param questionOpen a question over the board waits for an answer
 * @param placing      a tower is being placed
 */
record KeyContext(boolean menuShowing, Level level, boolean questionOpen, boolean placing) {

    enum Level {
        NONE,
        PLAYING,
        /** Won or lost: the board stays inspectable, but nothing may change the outcome. */
        OVER
    }
}
