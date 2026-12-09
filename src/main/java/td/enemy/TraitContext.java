package td.enemy;

/**
 * Per-mob inputs a shared {@link Trait} instance computes against.
 *
 * @param alliesNearby  how many other enemies stand within {@link #ALLY_REACH_CELLS} of it; counted only for a mob
 *                      with a trait that {@link Trait#readsAllies() reads it}, so {@code 0} for every other
 * @param alliesOnBoard how many other enemies are on the board, wherever they stand; counted on the same terms
 * @param critsSurvived how many crits have landed on it without killing it
 */
public record TraitContext(float healthFraction, int alliesNearby, int alliesOnBoard, int critsSurvived) {

    /** How far an ally may stand and still count as near. */
    public static final float ALLY_REACH_CELLS = 1.5f;

    /** No allies near, and no crit survived. */
    public TraitContext(float healthFraction) {
        this(healthFraction, 0, 0, 0);
    }
}
