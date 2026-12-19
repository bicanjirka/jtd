package td.enemy;

/**
 * An enemy as targeting and aiming see it: where it is, how far it has come, whether it may be aimed at, and its rank.
 * A consumer that uses one of the parts takes that part.
 */
public interface EnemyTarget extends EnemyPosition, PathProgress, TargetEligibility {

    /** Its rank, which a hunter aims by. Inherited by an ability spawn. */
    Rank getRank();

    /** Whether it would be hidden if nothing revealed it: a reveal shows it, but it still hides. */
    boolean hides();

    /** Whether it winds up a cast that a hit could break, which no hit is breaking yet and no shot has claimed. */
    boolean castsUnclaimed();
}
