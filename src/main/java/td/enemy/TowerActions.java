package td.enemy;

/** What a fired ability does to the towers. */
public interface TowerActions {

    /** Freezes the towers {@code freezing} describes. */
    void freezeTowers(FreezeTowersAction freezing);
}
