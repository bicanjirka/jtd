package td.tower;

import java.util.OptionalInt;

/**
 * A tower sold off the board, kept for the frame build while its moment lasts.
 *
 * @param tower  the tower as it stood when sold
 * @param atTick the tick of the first towers phase after the sale; empty until one ran
 */
public record Departure(Tower tower, OptionalInt atTick) {

    /** Sold, and no tick has run since. */
    static Departure unstamped(Tower tower) {
        return new Departure(tower, OptionalInt.empty());
    }

    /** This departure, stamped with {@code gameTime} if it was not yet. */
    Departure stampedAt(int gameTime) {
        return this.atTick.isPresent() ? this : new Departure(this.tower, OptionalInt.of(gameTime));
    }
}
