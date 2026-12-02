package td.tower.beacon;

/** Which of the Spotlight picks a Beacon owns: whom its lantern's beam holds, or none yet. */
public enum SpotlightPick {
    NONE,
    /** The strongest. */
    SEARCHLIGHT,
    /** The one about to leak. */
    LAST_LIGHT,
    /** The leader of a pack. */
    RINGLEADER
}
