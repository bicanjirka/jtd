package td.enemy;

import td.effect.Effect;

import java.util.Optional;

/**
 * One enemy walking a path: the parts it extends together, and what a roster, a frame builder or the inspector needs
 * of the whole mob. A consumer that uses one part takes that part (see {@link EnemyTarget}, {@link HitTaker}).
 * Concrete types are reached only through {@link EnemyMobVisitor}.
 */
public interface EnemyMob extends EnemyTarget, HitTaker, EffectTaker, EffectStatus, HeldEffects, HealthReadout, EnemyWalk,
        SelfSupport, GroundContact, TallyKeeper, CarryTaker {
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

    /**
     * Puts {@code effect} on at its full length, whatever its tenacity or what its traits keep out: a hold the board
     * itself lays. Nothing while it is away.
     */
    void impose(Effect effect);

    /**
     * Takes it back to where it stood {@code ticks} live ticks ago, held on the piece of its course it is on and on the
     * board, with no interpolation from where it was; never forward, though time turned back since may have left it
     * behind where it stood then.
     */
    void setBack(int ticks);

    /**
     * Claims the cast it winds up for the one shot that will break it, so that only one is spent on the cast at a time;
     * empty while it casts nothing, while a hit is already breaking the cast, or while another shot holds it.
     */
    Optional<CastClaim> claimCast();
}
