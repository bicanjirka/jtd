package td.enemy;

/** What a mechanic says of the squads its mob calls: the lane they walk, which need not be its own. */
public interface SquadLane extends MobMechanic {

    /** The lane a squad its mob calls now steps on, from where that lane begins. */
    int squadLane();
}
