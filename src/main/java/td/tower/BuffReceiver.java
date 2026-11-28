package td.tower;

/** What reaches a tower's stats from outside it. */
public interface BuffReceiver {
    /** Recomputes current stats from the towers on the board and this tower's upgrades. */
    void recalculateStats();

    /** Grants this tower {@code status}, as it would grant it to itself. */
    void receiveStatus(TowerStatus status);
}
