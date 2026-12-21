package td.ui.render;

/**
 * What a tower's spell is on the board apart from its cast: the colour and the mark of its pip in the gauge, which
 * {@code td.ui.paint.SpellLooks} holds.
 */
public enum SpellLook {
    /** A spell without a mark of its own. */
    UNMARKED,
    SNAP_SHOT,
    LONG_SHOT,
    ARC,
    SHOCKWAVE,
    THUNDERSTRIKE,
    STORM_CLOUD,
    DOOM,
    BLIGHT,
    BACKLASH,
    EFFIGY,
    UNCHAINED,
    EAGLES,
    ICE_SHOCKWAVE,
    /** Not a spell: an Aerie's Release, its pip filling with the freezes toward it. */
    RELEASE
}
