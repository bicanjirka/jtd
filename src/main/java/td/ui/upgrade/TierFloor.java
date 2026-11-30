package td.ui.upgrade;

/** What a tier's numeral strip and the gap under its band show. */
sealed interface TierFloor {

    /** A locked tier: the tower's XP toward the gate's, in the gap under its band. */
    record Gate(int xp, int needed) implements TierFloor {
    }

    /** The strip buys the tier's singles, with its key. */
    record Singles(boolean shortOfCash, boolean hovered) implements TierFloor {
    }

    /** Every single of the tier is owned. */
    record Bought() implements TierFloor {
    }

    /** Nothing: no single, or none on offer now. */
    record Empty() implements TierFloor {
    }
}
