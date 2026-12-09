package td.ui.render;

/** An enemy's rank as its body shows it, lowest first; the badge over it says the same in a glyph. */
public enum RankLook {
    GRUNT,
    SOLDIER,
    VETERAN,
    ELITE,
    /** A Champion and a Boss alike: a Boss's own body is designed with it. */
    CHAMPION;

    /** Whether this rank is {@code rank} or above it. */
    public boolean atLeast(RankLook rank) {
        return this.compareTo(rank) >= 0;
    }
}
