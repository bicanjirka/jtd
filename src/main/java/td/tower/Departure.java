package td.tower;

import java.util.OptionalDouble;

/**
 * A tower sold off the board, kept for the frame build while its moment lasts. A sale is a player's act, so it is
 * timed on the wall clock, which runs while the game is paused: a tower sold then sinks at once.
 *
 * @param tower     the tower as it stood when sold
 * @param atSeconds the wall-clock seconds of the first render pulse after the sale; empty until one ran
 */
public record Departure(Tower tower, OptionalDouble atSeconds) {

    /** Sold, and no render pulse has run since. */
    static Departure unstamped(Tower tower) {
        return new Departure(tower, OptionalDouble.empty());
    }

    /** This departure, stamped with {@code animationSeconds} if it was not yet. */
    Departure stampedAt(double animationSeconds) {
        return this.atSeconds.isPresent() ? this : new Departure(this.tower, OptionalDouble.of(animationSeconds));
    }
}
