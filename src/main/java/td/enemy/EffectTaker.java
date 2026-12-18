package td.enemy;

import td.damage.AttackOrigin;
import td.effect.Cleanse;
import td.effect.Effect;
import td.effect.EffectKind;

/** An enemy as a tower, a zone or an ability changes its effects: puts one on, holds one, or strips its defences. */
public interface EffectTaker {

    void applyEffect(Effect effect);

    /** {@link #applyEffect(Effect)} from {@code from}, which a trace names as what put it on. */
    default void applyEffect(Effect effect, AttackOrigin from) {
        this.applyEffect(effect);
    }

    /**
     * Holds its stack debuff {@code kind} through its next tick, building a stack every {@code ticksPerStack} up to
     * {@code cap} and losing none; of several holds the quickest and highest count, so they never add up. Once nothing
     * holds it, it loses a stack every {@code fadeTicks}, the longest any hold of its last held tick gave.
     */
    void holdStacks(EffectKind kind, int ticksPerStack, int cap, int fadeTicks);

    /** Takes {@code fraction} of the shield this enemy has now; none if it has no shield. */
    void breakShield(float fraction);

    /** Lifts what {@code cleanse} names of the effects it has. */
    void lift(Cleanse cleanse);
}
