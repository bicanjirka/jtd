package td.tower;

import td.tower.upgrade.UpgradeNode;

import java.util.OptionalInt;

/**
 * The last node a tower bought, what kind of step it was, and the tick of the tower's first turn after the purchase.
 *
 * @param node   the node bought last
 * @param kind   what the purchase changed of the tower
 * @param atTick the tick of the tower's turn that saw it
 */
public record NodeBought(UpgradeNode node, Kind kind, int atTick) {

    /** Ticks since the purchase was seen, if no more than {@code window} ticks before {@code gameTime}. */
    public OptionalInt ticksSince(int gameTime, int window) {
        int ticks = gameTime - this.atTick;
        return ticks >= 0 && ticks <= window ? OptionalInt.of(ticks) : OptionalInt.empty();
    }

    /** What a purchase changed of the tower. A purchase is a pick if it is one, else a step into a tier, and so on. */
    public enum Kind {
        /** The tower's first node in a tier above tier 0: it stepped into the tier. */
        TIER,
        /** A member of a cluster or of the fork: the tower took one of several ways. */
        PICK,
        /** Any other node: stats, a proc, a bonus. */
        NODE,
        /** A node that brings a mechanic of its own. */
        MECHANIC
    }
}
