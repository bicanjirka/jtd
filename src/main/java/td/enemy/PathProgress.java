package td.enemy;

/** How far an enemy has come along its path and how fast it goes on: what a tower ranks targets by. */
public interface PathProgress {

    /** How far along its lap this mob is, as a share of its own path so mobs on different paths compare; for ranking only. */
    int getProgression();

    /** How much of its own path it has walked, from {@code 0} at the start to {@code 1} at the exit. */
    float pathShare();

    /** How far it still has to walk to the exit of its own path, in pixels. */
    double distanceToExit();

    float getSpeed();
}
