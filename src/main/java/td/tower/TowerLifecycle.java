package td.tower;

/** What the engine and the roster drive a tower through: its turn, a wave's two ends and its leaving the board. */
public interface TowerLifecycle {
    /**
     * Start of the tower's turn: expires its timed statuses and re-reads its disruption, republishing stats only on a
     * change.
     *
     * @return whether its stats or what it gives other towers changed
     */
    boolean beginTick(int gameTime);

    void doTick(int gameTime);

    /**
     * Game loop, when the wave's last enemy is gone: ends everything the wave built up in this tower. Its turret
     * keeps its pose and turns to rest over the next ticks.
     */
    void endWave();

    /** Game loop, as a wave starts: {@link #endWave()}, with the turret at rest, so every wave starts alike. */
    void readyForWave();

    /**
     * Detaches this tower on sell or level teardown. A tower that subscribes to anything must
     * unsubscribe here, or it leaks into the next level.
     */
    void doCleanup();
}
