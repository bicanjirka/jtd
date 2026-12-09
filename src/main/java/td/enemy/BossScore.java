package td.enemy;

/**
 * What killing a Boss scores, set by hand since a Boss pays no bounty to weigh: the earlier on its path it falls, the
 * more, from twice its points where it enters to its points at the exit.
 *
 * @param points what a kill at the very end of its path scores; never below nothing
 */
public record BossScore(int points) {

    public BossScore {
        if (points < 0) {
            throw new IllegalArgumentException("A Boss's score is never below nothing, was " + points);
        }
    }

    /** What a kill scores once the Boss has walked {@code pathShare} of its path, from 0 to 1. */
    public int at(float pathShare) {
        return Math.round(this.points * (2f - Math.clamp(pathShare, 0f, 1f)));
    }
}
