package td.enemy;

import td.effect.EffectKind;

import java.util.Set;

/**
 * Per-mob inputs a shared {@link Trait} instance computes against.
 *
 * @param alliesNearby  how many other enemies stand within {@link #ALLY_REACH_CELLS} of it; counted only for a mob
 *                      with a trait that {@link Trait#readsAllies() reads it}, so {@code 0} for every other
 * @param alliesOnBoard how many other enemies are on the board, wherever they stand; counted on the same terms
 * @param critsSurvived how many crits have landed on it without killing it
 * @param effects       the kinds of effect on it
 */
public record TraitContext(float healthFraction, int alliesNearby, int alliesOnBoard, int critsSurvived,
                           Set<EffectKind> effects) {

    /** How far an ally may stand and still count as near. */
    public static final float ALLY_REACH_CELLS = 1.5f;

    /** No allies near, no crit survived, and no effect on it. */
    public TraitContext(float healthFraction) {
        this(healthFraction, 0, 0, 0);
    }

    /** No effect on it. */
    public TraitContext(float healthFraction, int alliesNearby, int alliesOnBoard, int critsSurvived) {
        this(healthFraction, alliesNearby, alliesOnBoard, critsSurvived, Set.of());
    }

    public TraitContext withEffects(Set<EffectKind> kinds) {
        return new TraitContext(this.healthFraction, this.alliesNearby, this.alliesOnBoard, this.critsSurvived, kinds);
    }
}
