package td.enemy;

/** How far a ground zone reaches an enemy; a stronger rule among an enemy's traits wins. */
public enum GroundReach {
    /** Every part of its pulse. */
    FULL,
    /** Its damage, heal and marks, but no slow or freeze: the ground can't hold the enemy. */
    DAMAGE_ONLY,
    /** Nothing: the enemy is not on the ground. */
    NONE
}
