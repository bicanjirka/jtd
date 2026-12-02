package td.tower;

import java.util.Optional;
import java.util.OptionalInt;

/**
 * The moments of a tower's growth the board draws, each stamped with the tick of the tower's turn that saw it. A tower
 * a save brought back was neither placed nor bought anything now.
 */
public interface TowerMoments {

    /** The last rise of its highest open tier, stamped at the start of the tower's turn. */
    TierRise tierRise();

    /**
     * Ticks since the tower's first turn after it was placed, if that was no more than {@code window} ticks before
     * {@code gameTime}. Empty for a tower a save brought back: it was not placed now.
     */
    OptionalInt ticksSincePlaced(int gameTime, int window);

    /** The last node it bought, stamped at the start of the tower's turn after the purchase; empty for a save's. */
    Optional<NodeBought> nodeBought();
}
