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
    /** Unchained with a daemon in the tank, as the spell bar shows it. */
    SOUL_HUNT,
    /** Unchained with a dragon in the tank. */
    DRAGON_FLIGHT,
    /** Unchained with a yeti in the tank. */
    WHITEOUT,
    EAGLES,
    ICE_SHOCKWAVE,
    /** A Mortar's plane over its line. */
    AIR_STRIKE,
    /** An Obelisk's standing stone on a lane. */
    MENHIR,
    /** A Beacon's light, thrown. */
    LIGHTFALL,
    /** A level's spell: it lifts a tower's morale or breaks an enemy's. */
    MORALE,
    /** A level's spell: the floor opens and takes the enemies over it. */
    BREACH,
    /** Not a spell: an Aerie's Release, its pip filling with the freezes toward it. */
    RELEASE
}
