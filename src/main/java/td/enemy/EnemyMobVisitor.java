package td.enemy;

/**
 * Double dispatch over the concrete {@link EnemyMob} types, so rendering needs no type checks.
 * Adding a method forces every visitor to handle the new type.
 */
public interface EnemyMobVisitor<R> {
    /** Any mob of the game, as the type that has all its parts. */
    EnemyMobVisitor<DefinedEnemyMob> AS_DEFINED = mob -> mob;

    R visitDefined(DefinedEnemyMob mob);
}
