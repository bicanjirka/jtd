package td.ui.render;

import td.board.BoardMood;

/**
 * How the board's ground lies in one frame.
 *
 * @param asked  the mood the fight asks for
 * @param turned whether the ground's own motif lies turned over, as the level's lanes run while a fight has turned them
 */
public record GroundMood(BoardMood asked, boolean turned) {

    private static final float BLACKEST = 0.95f;
    private static final GroundMood CALM = new GroundMood(BoardMood.calm(), false);

    /** The level's own ground. */
    public static GroundMood calm() {
        return CALM;
    }

    /** The ground in {@code asked}, {@code turned} over or not: this one where that is how it lies. */
    public GroundMood changedTo(BoardMood asked, boolean turned) {
        return turned == this.turned && asked.equals(this.asked) ? this : new GroundMood(asked, turned);
    }

    /** How dark it is: 0 in the level's own light, 1 on black ground. */
    public float share() {
        return this.asked.darkness().share();
    }

    /** How much of the ground's own tone its dark covers, from 0 on. */
    public float cover() {
        return BLACKEST * this.share() * (1.5f - 0.5f * this.share());
    }
}
