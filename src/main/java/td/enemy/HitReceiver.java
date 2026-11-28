package td.enemy;

import td.damage.AttackOrigin;
import td.effect.Effect;
import td.effect.EffectKind;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * An enemy as a hit sees it: what lands, what it is already suffering, and whether it died. A consumer that uses one
 * of the parts it extends takes that part.
 */
public interface HitReceiver extends HitTaker {

    void applyEffect(Effect effect);

    /** {@link #applyEffect(Effect)} from {@code from}, which a trace names as what put it on. */
    default void applyEffect(Effect effect, AttackOrigin from) {
        this.applyEffect(effect);
    }

    /** Takes {@code fraction} of the shield this enemy has now; none if it has no shield. */
    void breakShield(float fraction);

    /** Whether an effect of {@code kind} is active. */
    boolean hasEffect(EffectKind kind);

    /** Stacks of the active {@code kind}; {@code 0} when inactive or the kind does not stack. */
    int effectStacks(EffectKind kind);

    /** All the damage that has landed on it so far, hits and periodic damage alike, in units. */
    long damageTaken();

    /** Every effect active on it now, in kind order; a dead enemy keeps the ones it died under. */
    List<Effect> activeEffects();

    /** The active effect of {@code kind}, if there is one. */
    default Optional<Effect> activeEffect(EffectKind kind) {
        return this.activeEffects().stream().filter(effect -> effect.kind() == kind).findFirst();
    }

    /** Whether an effect that {@link EffectKind#stopsEnemy() stops it} is active. */
    default boolean isStopped() {
        for (EffectKind kind : EffectKind.stopping()) {
            if (this.hasEffect(kind)) {
                return true;
            }
        }
        return false;
    }

    /** Whether its abilities are kept from firing: it is stopped, or Silenced. */
    default boolean isSilenced() {
        return this.isStopped() || this.hasEffect(EffectKind.SILENCED);
    }

    /** Removes the shield and the heal it has, if any. */
    void dispelRestoratives();

    /**
     * Holds its stack debuff {@code kind} through its next tick, building a stack every {@code ticksPerStack} up to
     * {@code cap} and losing none; of several holds the quickest and highest count, so they never add up.
     */
    void holdStacks(EffectKind kind, int ticksPerStack, int cap);

    /** Active effect kinds, in a stable order. */
    Set<EffectKind> activeEffectKinds();

    boolean isDead();

    /** Paid on death, and lost as score if it leaks. */
    int getBounty();
}
