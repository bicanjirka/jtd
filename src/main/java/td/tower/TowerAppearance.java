package td.tower;

import java.util.OptionalInt;

/** What the board draws of a tower besides where it stands: its kind's own state and the moments it is in. */
public interface TowerAppearance {
    <R> R accept(TowerVisitor<R> visitor);

    /** Whether an enemy's disruption weakens this tower right now. */
    boolean isDisrupted();

    /** The last rise of its highest open tier, stamped at the start of the tower's turn. */
    TierRise tierRise();

    /**
     * Ticks since the tower's first turn after it was placed, if that was no more than {@code window} ticks before
     * {@code gameTime}. Empty for a tower a save brought back: it was not placed now.
     */
    OptionalInt ticksSincePlaced(int gameTime, int window);
}
