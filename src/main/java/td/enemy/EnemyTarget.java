package td.enemy;

/**
 * An enemy as targeting and aiming see it: where it is, how far it has come, whether it may be aimed at, and its rank.
 * A consumer that uses one of the parts takes that part.
 */
public interface EnemyTarget extends EnemyPosition, PathProgress, TargetEligibility {

    /** Its rank, which a hunter aims by. Inherited by an ability spawn. */
    Rank getRank();
}
