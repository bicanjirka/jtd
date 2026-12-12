package td.enemy;

import td.effect.EffectKind;

import java.util.Set;

/**
 * Per-mob inputs a shared {@link Trait} instance computes against.
 *
 * @param alliesNearby  how many other enemies stand within {@link #ALLY_REACH_CELLS} of it; counted only for a mob
 *                      with a trait that {@link Trait#reads() reads it}, so {@code 0} for every other
 * @param alliesOnBoard how many other enemies are on the board, wherever they stand; counted on the same terms
 * @param critsSurvived how many crits have landed on it without killing it
 * @param phase         the phase of its {@link Phases} it has fought its way to, the first being 0: healing undoes none
 * @param effects       the kinds of effect on it
 * @param farmed        what it gathered over its walk; {@link Farmed#nothing()} unless a trait reads it
 * @param calledFallen  how many of the bodies it called were killed; counted on the same terms as its allies
 * @param healthLowest  the lowest share of its full health it has been down to, which no heal raises
 * @param spurredTicks  for how many ticks a rule of its fight has driven it on, 0 while none does: the line its last
 *                      lap left lies where it stands, or it charges; only for a mob with such a rule
 */
public record TraitContext(float healthFraction, int alliesNearby, int alliesOnBoard, int critsSurvived,
                           int phase, Set<EffectKind> effects, Farmed farmed, int calledFallen, float healthLowest,
                           int spurredTicks) {

    /** How far an ally may stand and still count as near. */
    public static final float ALLY_REACH_CELLS = 1.5f;

    /** No allies near, no crit survived, in its first phase, and no effect on it. */
    public TraitContext(float healthFraction) {
        this(healthFraction, 0, 0, 0);
    }

    /** In its first phase, and no effect on it. */
    public TraitContext(float healthFraction, int alliesNearby, int alliesOnBoard, int critsSurvived) {
        this(healthFraction, alliesNearby, alliesOnBoard, critsSurvived, 0, Set.of(), Farmed.nothing(), 0,
                healthFraction, 0);
    }

    /** Whether a rule of its fight drives it on now. */
    public boolean spurred() {
        return this.spurredTicks > 0;
    }
}
