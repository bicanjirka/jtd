package td.sound.scene;

/** How a cue sounds while it is listed. */
public enum CueKind {
    /** Once for each happening. */
    ONCE,
    /** Once for each happening, from the scene that gives it a number, but no longer than it is listed. */
    HELD,
    /** On and on for as long as it stands. */
    LOOP,
    /** Now and then for as long as it stands, at moments nothing in the game decides. */
    SCATTERED;

    /** Whether each happening of it starts it, and not that it stands. */
    public boolean isStarted() {
        return this == ONCE || this == HELD;
    }
}
