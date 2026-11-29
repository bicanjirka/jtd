package td.tower;

/** What a kind of tower does on its turn and at a wave's two ends. */
public interface TowerTurn {
    /** Its turn at {@code gameTime}. */
    void act(int gameTime);

    /** Drops its own fight state: its clock, targets, counters and stores. */
    void endFight();

    /** Puts a turret or beam at its rest heading at once; nothing for a kind that has none. */
    default void takeRestPose() {
    }
}
