package td.tower;

/** What a saved game takes from a tower and gives back to the one rebuilt in its place. */
public interface TowerRecordKeeper {
    /** What it carries into the next wave: what it earned, what it was bought for, what of it is used. */
    TowerRecord record();

    /**
     * Takes up {@code tally} and {@code use} in place of its own: for a tower just rebuilt from a saved game. What it
     * was bought for is fixed when it is built, at the saved price, so it is not taken up here.
     */
    void restore(TowerTally tally, TowerUse use);
}
