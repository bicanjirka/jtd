package td.ui.render;

/**
 * What a boss's fight has made of the board's ground: one mood sweeping out over another from where the boss stands.
 *
 * @param swept how far the sweep has got: 1 once the whole ground is in {@code mood}
 * @param x     the board pixel the sweep runs out from
 */
public record BoardDark(GroundMood from, GroundMood mood, float swept, float x, float y) {

    private static final BoardDark NONE = settled(GroundMood.calm());

    /** The level's own board. */
    public static BoardDark none() {
        return NONE;
    }

    public static BoardDark settled(GroundMood mood) {
        return new BoardDark(mood, mood, 1f, 0f, 0f);
    }

    public boolean isSettled() {
        return this.swept >= 1f;
    }

    /** How dark the board is as a whole: 0 in the level's own light, 1 on black ground. */
    public float share() {
        float before = this.from.share();
        return before + (this.mood.share() - before) * this.swept;
    }

    /** How much of its own tone the dark covers where {@code share} of the sweep has come over the ground. */
    public double coverUnder(double share) {
        double before = this.from.cover();
        return before + (this.mood.cover() - before) * share;
    }
}
