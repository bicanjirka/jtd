package td.enemy;

import td.effect.EffectKind;

/** Whether an enemy is under an effect and how heavily: what a hit bonus, a proc or a target query asks. */
public interface EffectStatus {

    /** Whether an effect of {@code kind} is active. */
    boolean hasEffect(EffectKind kind);

    /** Stacks of the active {@code kind}; {@code 0} when inactive or the kind does not stack. */
    int effectStacks(EffectKind kind);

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
}
