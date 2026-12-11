package td.enemy;

/** What a fired ability does to the towers. */
public interface TowerActions {

    /** Freezes the towers {@code freezing} describes. */
    void freezeTowers(FreezeTowersAction freezing);

    /** Puts out the towers that light others, or lets some light again, as {@code blackout} describes. */
    void turnLights(BlackoutAction blackout);
}
