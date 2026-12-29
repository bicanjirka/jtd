package td.enemy;

import td.damage.AttackOrigin;
import td.effect.Effect;
import td.effect.EffectKind;

/** An enemy as a tower, a zone, an ability or the board puts an effect on it, or holds one on it. */
public interface EffectTaker {

    void applyEffect(Effect effect);

    /** {@link #applyEffect(Effect)} from {@code from}, which a trace names as what put it on. */
    default void applyEffect(Effect effect, AttackOrigin from) {
        this.applyEffect(effect);
    }

    /**
     * Puts {@code effect} on at its full length, whatever its tenacity or what its traits keep out: a hold the board
     * itself lays. Nothing while it is away.
     */
    void impose(Effect effect);

    /** Takes the effect of {@code kind} off it, away or not: what {@link #impose imposed} it has let go of it. */
    void release(EffectKind kind);

    /**
     * Holds its stack debuff {@code kind} through its next tick, building a stack every {@code ticksPerStack} up to
     * {@code cap} and losing none; of several holds the quickest and highest count, so they never add up. Once nothing
     * holds it, it loses a stack every {@code fadeTicks}, the longest any hold of its last held tick gave.
     */
    void holdStacks(EffectKind kind, int ticksPerStack, int cap, int fadeTicks);
}
