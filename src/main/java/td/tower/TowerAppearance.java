package td.tower;

/** What the board draws of a tower besides where it stands: its kind's own state and whether it is frozen. */
public interface TowerAppearance {
    <R> R accept(TowerVisitor<R> visitor);

    /** Whether an enemy froze it, so that it neither turns nor acts now. */
    boolean isFrozen();
}
