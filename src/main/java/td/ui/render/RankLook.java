package td.ui.render;

/** An enemy's rank as its body shows it, lowest first; the badge over it says the same in a glyph. */
public enum RankLook {
    GRUNT,
    SOLDIER,
    VETERAN,
    ELITE,
    BOSS;

    /** Whether this rank is {@code rank} or above it. */
    public boolean atLeast(RankLook rank) {
        return this.compareTo(rank) >= 0;
    }
}
