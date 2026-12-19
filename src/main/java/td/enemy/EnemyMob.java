package td.enemy;

/**
 * One enemy walking a path: the parts it extends together, and what a roster, a frame builder or the inspector needs
 * of the whole mob. A consumer that uses one part takes that part (see {@link EnemyTarget}, {@link HitReceiver}).
 * Concrete types are reached only through {@link EnemyMobVisitor}.
 */
public interface EnemyMob extends EnemyTarget, HitReceiver, EnemyWalk, SelfSupport, GroundContact, TallyKeeper,
        CarryTaker, LaneSetback, CastClaimTaker {
    void doTick(int gameTime);

    <R> R accept(EnemyMobVisitor<R> visitor);

    /** Whether it died to damage: a leak or a hatch also ends a walk, but neither is a kill. */
    default boolean wasKilled() {
        return this.fate() == EnemyInspection.Fate.KILLED;
    }

    /** Whether it is still waiting out its spawn delay, not yet on the board. */
    boolean isInactive();

    /** A snapshot of it for display, taken on the thread that owns it. */
    EnemyInspection inspect();
}
