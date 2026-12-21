package td.ui.render;

/**
 * Something a tower holds that shows on it for as long as it is held. Cues combine: each sits on its own part, so a
 * tower holding several shows them all. A look that has no part for a cue ignores it.
 */
public enum TowerCue {
    /** A longer barrel or nozzle: the one thing more reach changes on a head. */
    LONG_BARREL,
    /** A thick barrel, for heavier rounds. */
    HEAVY_BARREL,
    /** A ribbon tied round the barrel, which a Frenzy turns red and whips about. */
    RIBBON,
    /** The head shaken about, its ribbon red. */
    FRENZY,
    /** The scope lit red: its sight lies on an enemy it singled out. */
    SINGLES_OUT,
    /** Bands round the barrel, dark until a Grudge fills them. */
    GRUDGE_BANDS,
    /** A store that is full: the part that holds it glows steadily and turns pale. */
    CHARGED,
    /** Three barrels bound together, for a volley at one target. */
    BOUND_BARRELS,
    /** Three barrels side by side, for a volley laid along the path. */
    BARREL_ROW,
    /** A stream pouring: a white-hot tip, no pilot flame. */
    STREAMING,
    /** A dragon coiled under the gun. */
    DRAGONS_BREATH,
    /** A yeti under the gun, the gun strapped to its back. */
    YETIS_BREATH,
    /** A Scorcher's captive out on the board: the gun on a bare stand, its chains broken. */
    CAPTIVE_LOOSE,
    /** A release that waits: the tip turns white and glows. */
    RELEASE_READY,
    /** An Alarm that rings: the window up the spire is lit. */
    ALARM_RINGING,
    /** A whiter light. */
    DAYLIGHT,
    /** A light so hard that it burns through slits in dark glass. */
    GLARE,
    SHOCKWAVE,
    THUNDERSTRIKE,
    HEX_DOOM,
    HEX_BLIGHT,
    HEX_BACKLASH,
    /** Claws closed over what they hold, as on a throat. */
    CHOKING_HEXES,
    QUICK_LOAD,
    PRISM,
    MAGAZINE,
    EXECUTIONER,
    NUKE_LOADED,
    WIDE_NOZZLE,
    SEARCHLIGHT,
    LAST_LIGHT,
    RINGLEADER,
    DEEP_TOLL
}
