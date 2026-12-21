package td.enemy;

/**
 * An enemy as a hit sees it: what lands, what it is already suffering, and whether it died. A consumer that uses one
 * of the parts takes that part.
 */
public interface HitReceiver extends HitTaker, EffectTaker, ImposedEffectTaker, EffectStatus, HeldEffects, HealthReadout {
}
