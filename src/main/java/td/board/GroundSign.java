package td.board;

/**
 * What a level's ground bears for the boss that belongs to it: the level speaks first, most signs from its first round, and
 * some signs say what is left after the boss. Each is drawn from the level's lanes and the rounds sent, so a load, a
 * restart or a jump shows it right with nothing saved.
 */
public enum GroundSign {
    /** Nothing. */
    NONE,
    /** A hairline crack along the lane its boss walks, until the boss's round is sent. */
    SEAM,
    /** A pale star wherever two lanes cross. */
    STARS,
    /** Dark husks of old eggs beside the lane. */
    HUSKS,
    /** A scorched iron plate wherever another lane cuts the boss's, soot fanned along that lane, once the boss's round is sent. */
    SOOT,
    /**
     * A thread of sand falling at the waist, where the lanes cross nearest the middle, onto a heap that grows round by round;
     * once the boss's round is sent, a mark at each place it may stand.
     */
    SAND
}
