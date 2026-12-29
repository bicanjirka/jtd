package td.spell;

import td.board.Landmark;
import td.path.Vec2;

/**
 * One splash, for the board: out of which {@code pond}, the middle of its cells {@code at}, how far it wets, and since
 * which tick.
 *
 * @param radius in board pixels
 */
public record SplashMark(Landmark pond, Vec2 at, float radius, int from) implements LevelSpellMark {
}
