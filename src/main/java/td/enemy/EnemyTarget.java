package td.enemy;

/**
 * An enemy as targeting and aiming see it: where it is, how far it has come, and whether it may be aimed at. A
 * consumer that uses one of the parts takes that part.
 */
public interface EnemyTarget extends EnemyPosition, PathProgress, TargetEligibility {
}
