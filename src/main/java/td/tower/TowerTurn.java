package td.tower;

/** A tower's turn, as the engine runs it: every tower begins it, then each acts or stands down. */
public interface TowerTurn {
    /**
     * Start of the tower's turn: expires its timed statuses and re-reads its disruption, republishing stats only on a
     * change.
     *
     * @return whether its stats or what it gives other towers changed
     */
    boolean beginTick(int gameTime);

    void doTick(int gameTime);

    /**
     * Its turn in place of {@link #doTick} once the level is over: what it has sent or laid already lands and runs out,
     * and it starts nothing.
     */
    void standDown(int gameTime);
}
