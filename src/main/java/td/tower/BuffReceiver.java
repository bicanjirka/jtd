package td.tower;

/** What reaches a tower's stats and abilities from outside it. */
public interface BuffReceiver {
    /** Recomputes current stats from the towers on the board and this tower's upgrades. */
    void recalculateStats();

    /** Whether it attacks at all, so what speeds its attacks does something. */
    boolean attacks();

    /** Grants this tower {@code status}, as it would grant it to itself. */
    void receiveStatus(TowerStatus status);

    /** Fills the bar of every ability it owns, as if it had earned all a bar holds. Game loop only. */
    void fillAbilityBars();
}
