package td.enemy;

/** What a fired ability does to the towers. */
public interface TowerActions {

    /** Freezes the towers {@code freezing} describes. */
    void freezeTowers(FreezeTowersAction freezing);

    /** Puts out the towers that light others, or lets them light again, as {@code lights} describes. */
    void turnLights(LightsAction lights);
}
