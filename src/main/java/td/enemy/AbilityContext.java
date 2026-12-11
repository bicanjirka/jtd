package td.enemy;

/**
 * What {@link AbilityEvaluator} reads of one mob on one tick to decide whether a trigger fires: a narrow seam rather
 * than the mob, so evaluation is testable against a fake. What a fired ability does goes through
 * {@link AbilityActions}.
 */
public interface AbilityContext extends CasterMoments, CasterStanding, CasterEffects, CasterCrossings {
}
