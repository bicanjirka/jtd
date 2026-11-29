package td.enemy;

/**
 * The question an {@link Affix} answers for the player, declared in the order an enemy's name lists the families. A
 * slot carries at most one affix of a family that {@link #onePerSlot()}.
 */
public enum AffixFamily {
    /** What it does to the others. */
    AURA,
    /** How it plays differently. */
    TRICK,
    /** Where it is tougher. */
    STAT,
    /** Which tower stops working. */
    PROOF,
    /** What the player should bring. */
    KIND;

    /** Whether a slot may carry only one affix of this family. */
    public boolean onePerSlot() {
        return switch (this) {
            case AURA, KIND -> true;
            case TRICK, STAT, PROOF -> false;
        };
    }
}
