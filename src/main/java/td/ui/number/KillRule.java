package td.ui.number;

/** How the density rule treats the hit that kills. */
enum KillRule {
    /** Like any other hit. */
    AS_ANY_HIT,
    /** Before every other hit but a crit, and needing no bar, but under the caps. */
    FIRST_UNDER_CAP,
    /** Whatever the bar and the caps, up to the ceiling. */
    ALWAYS
}
