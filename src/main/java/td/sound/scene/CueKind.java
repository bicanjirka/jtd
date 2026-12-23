package td.sound.scene;

/** How a cue sounds while it is listed. */
public enum CueKind {
    /** Once for each happening. */
    ONCE,
    /** On and on for as long as it stands. */
    LOOP,
    /** Now and then for as long as it stands, at moments nothing in the game decides. */
    SCATTERED
}
