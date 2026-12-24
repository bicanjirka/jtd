package td.enemy;

import td.effect.EffectKind;

/**
 * What {@link AbilityEvaluator} reads of one mob on one tick to decide whether a trigger fires: a narrow seam rather
 * than the mob, so evaluation is testable against a fake. What a fired ability does goes through
 * {@link AbilityActions}.
 */
public interface AbilityContext extends CasterMoments, CasterStanding {

    /** A {@code kind} it did not hold has just landed on it. True only on the tick it is seen. */
    boolean justGained(EffectKind kind);

    /** A {@code kind} it held has just left it. True only on the tick it is seen. */
    boolean justLost(EffectKind kind);
}
