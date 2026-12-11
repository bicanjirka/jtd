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
 * @param onTrail       whether the line its last lap left lies where it stands; only for a mob one of whose traits reads it
 */
public record TraitContext(float healthFraction, int alliesNearby, int alliesOnBoard, int critsSurvived,
                           int phase, Set<EffectKind> effects, Farmed farmed, int calledFallen, float healthLowest,
                           boolean onTrail) {

    /** How far an ally may stand and still count as near. */
    public static final float ALLY_REACH_CELLS = 1.5f;

    /** No allies near, no crit survived, in its first phase, and no effect on it. */
    public TraitContext(float healthFraction) {
        this(healthFraction, 0, 0, 0);
    }

    /** In its first phase, and no effect on it. */
    public TraitContext(float healthFraction, int alliesNearby, int alliesOnBoard, int critsSurvived) {
        this(healthFraction, alliesNearby, alliesOnBoard, critsSurvived, 0, Set.of(), Farmed.nothing(), 0,
                healthFraction, false);
    }

    public TraitContext withEffects(Set<EffectKind> kinds) {
        return new TraitContext(this.healthFraction, this.alliesNearby, this.alliesOnBoard, this.critsSurvived,
                this.phase, kinds, this.farmed, this.calledFallen, this.healthLowest, this.onTrail);
    }

    public TraitContext withPhase(int reached) {
        return new TraitContext(this.healthFraction, this.alliesNearby, this.alliesOnBoard, this.critsSurvived, reached,
                this.effects, this.farmed, this.calledFallen, this.healthLowest, this.onTrail);
    }

    public TraitContext withFarmed(Farmed gathered) {
        return new TraitContext(this.healthFraction, this.alliesNearby, this.alliesOnBoard, this.critsSurvived,
                this.phase, this.effects, gathered, this.calledFallen, this.healthLowest, this.onTrail);
    }

    public TraitContext withCalledFallen(int killed) {
        return new TraitContext(this.healthFraction, this.alliesNearby, this.alliesOnBoard, this.critsSurvived,
                this.phase, this.effects, this.farmed, killed, this.healthLowest, this.onTrail);
    }

    public TraitContext withLowest(float share) {
        return new TraitContext(this.healthFraction, this.alliesNearby, this.alliesOnBoard, this.critsSurvived,
                this.phase, this.effects, this.farmed, this.calledFallen, share, this.onTrail);
    }

    public TraitContext withOnTrail(boolean onIt) {
        return new TraitContext(this.healthFraction, this.alliesNearby, this.alliesOnBoard, this.critsSurvived,
                this.phase, this.effects, this.farmed, this.calledFallen, this.healthLowest, onIt);
    }
}
