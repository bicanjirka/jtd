package td.enemy;

import td.effect.EffectKind;

/** What just came onto or off a caster, for a trigger that answers an effect. True only on the tick it is seen. */
public interface CasterEffects {

    /** A {@code kind} it did not hold has just landed on it. */
    boolean justGained(EffectKind kind);

    /** A {@code kind} it held has just left it. */
    boolean justLost(EffectKind kind);

    /** What weakens it has just lit the last of its candles. */
    boolean justLitItsCandles();
}
