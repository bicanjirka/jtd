package td.tower;

/** What the board draws of a tower besides where it stands: its kind's own state and how enemies weaken it. */
public interface TowerAppearance {
    <R> R accept(TowerVisitor<R> visitor);

    /** Whether an enemy's disruption weakens this tower right now. */
    boolean isDisrupted();

    /** How hard enemies disrupt it now, from 0 (not at all) to 1; what a look scales by, not a verdict. */
    float disruptionStrength();

    /** Whether blinding over it makes its hits miss now. */
    boolean isBlinded();

    /** Whether an enemy froze it, so that it neither turns nor acts now. */
    boolean isFrozen();
}
