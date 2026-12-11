package td.enemy;

/** What a mechanic says of the squads its mob calls: the lane they walk, which need not be its own, and where on it they come in. */
public interface SquadLane extends MobMechanic {

    /** The lane a squad its mob calls now steps on. */
    int squadLane();

    /** How far along that lane it steps on, in board pixels: where the lane begins, unless the mechanic says otherwise. */
    default double squadFrom() {
        return 0;
    }
}
