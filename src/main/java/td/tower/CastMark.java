package td.tower;

import td.path.Vec2;
import td.term.Term;

/**
 * A player's spell as a tower cast it, for the presentation.
 *
 * @param spell what the player calls it
 * @param at    where the board first shows the cast
 * @param tick  the tick its cooldown started over on
 */
public record CastMark(Term spell, Vec2 at, int tick) {
}
