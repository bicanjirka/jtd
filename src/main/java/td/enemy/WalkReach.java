package td.enemy;

/** Where a mob's walk went, for whoever asks whether it came by: when it entered and what ground it covered. */
public interface WalkReach {

    /**
     * The mob's place in the order mobs went live, from {@link EnemyRoster#recordEntry()}: a tower
     * built after it entered compares it with {@link EnemyRoster#entries()}. {@code 0} for a mob
     * that never entered.
     */
    long entryOrdinal();

    /** Whether the mob ever went live. One killed while it still waited did not, though it is dead and waits no longer. */
    default boolean hasEntered() {
        return this.entryOrdinal() > 0;
    }

    /**
     * Whether the stretch of path this mob walked, from where it appeared to where it is now,
     * came within {@code radius} pixels of the point.
     */
    boolean walkedWithin(double x, double y, double radius);
}
