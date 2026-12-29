package td.enemy;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.Cleanse;
import td.effect.EffectKind;
import td.zone.ZoneKind;

import java.util.Optional;

/**
 * One enemy walking a path: everything an enemy answers, for what holds whole enemies. What uses one part of it takes
 * that part's interface (see {@link EnemyTarget}, {@link EffectTaker}); what nothing takes alone is asked of the whole,
 * here, under the job it belongs to. Concrete types are reached only through {@link EnemyMobVisitor}.
 */
public interface EnemyMob extends EnemyTarget, EffectTaker, EffectStatus, HeldEffects, HealthReadout, EnemyWalk, TallyKeeper {
    void doTick(int gameTime);

    <R> R accept(EnemyMobVisitor<R> visitor);

    /** Whether it died to damage: a leak or a hatch also ends a walk, but neither is a kill. */
    default boolean wasKilled() {
        return this.fate() == EnemyInspection.Fate.KILLED;
    }

    /** Whether it has stepped off the board until those it sent in its place have ended. */
    boolean waitsForSent();

    /** Whether it is still waiting out its spawn delay, not yet on the board. */
    boolean isInactive();

    /** A snapshot of it for display, taken on the thread that owns it. */
    EnemyInspection inspect();

    /**
     * Claims the cast it winds up for the one shot that will break it, so that only one is spent on the cast at a time;
     * empty while it casts nothing, while a hit is already breaking the cast, or while another shot holds it.
     */
    Optional<CastClaim> claimCast();

    // As a hit lands on it: the hit itself, and what its defences would make of one.

    /**
     * Applies a hit from {@code attacker}: what reached health, which may be less, more (a crit) or
     * nothing, and what a shield absorbed of it. Credit {@link HitResult#credited()}, not the argument.
     */
    HitResult takeHit(Damage damage, AttackProfile attacker);

    /** {@link #takeHit} for a caller that only needs what reached health. */
    default Damage doDamage(Damage damage, AttackProfile attacker) {
        return this.takeHit(damage, attacker).landed();
    }

    /** A hit from an attacker with no crit or penetration. */
    default Damage doDamage(Damage damage) {
        return this.doDamage(damage, AttackProfile.none());
    }

    /** Its armor and its plating now, together, in points. */
    float armorAndPlating();

    /** The share of true damage that lands on it now: all of it, but for a boss's guard that holds true damage too. */
    float trueDamageShare();

    /**
     * The share of the fuel {@code attacker} pours into its {@code pool} that comes to burn it: none of a pool its traits
     * keep out, else what its tenacity lets in and its resistances let land now; shields and insulation stay out.
     */
    float burningShare(EffectKind pool, AttackProfile attacker);

    // What is taken off it: a share of its shield, or effects it has.

    /** Takes {@code fraction} of the shield this enemy has now; none if it has no shield. */
    void breakShield(float fraction);

    /** Lifts what {@code cleanse} names of the effects it has. */
    void lift(Cleanse cleanse);

    // What a tower's spell may do with its walk: take it up and carry it back along its course, or set it back.

    /**
     * It is taken up after {@code afterTicks} more of its ticks, walking meanwhile, and carried back along its course
     * {@code pixels} at {@code pixelsPerTick}, whatever slows it, never past the start of the piece of its course it is
     * on; Airborne while carried, then it walks on. Nothing, while it is already to be carried or carried.
     */
    void carryBack(int afterTicks, double pixels, double pixelsPerTick);

    /**
     * Its carrier still holds it, as it must on every tick from the one it sent for it: a carry nobody held since its
     * last step, as one whose tower was sold, sets it down where it is.
     */
    void holdUp();

    /** Whether it is to be carried back, or is carried now. */
    boolean isCarried();

    /** Whether it was ever sent to be carried back, by whichever tower. */
    boolean wasCarried();

    /**
     * Takes it back to where it stood {@code ticks} live ticks ago, held on the piece of its course it is on and on the
     * board, with no interpolation from where it was; never forward, though time turned back since may have left it
     * behind where it stood then.
     */
    void setBack(int ticks);

    // Whether it helps itself or its allies: what a hex that turns help into harm looks for.

    /** Whether one of its abilities puts an effect on itself or on others: a heal, a shield, a vanishing. */
    boolean appliesEffects();

    /** Whether a tick would bring it health, from a trait or a heal. */
    boolean regenerates();

    // What the ground zones under it can do to it, as its traits say.

    /** Whether a zone of {@code kind} reaches it at all. */
    boolean standsOn(ZoneKind kind);

    /** Whether a zone of {@code kind} can slow or freeze it, beyond what else it does. */
    boolean heldBy(ZoneKind kind);
}
