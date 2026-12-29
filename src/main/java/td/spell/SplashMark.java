package td.spell;

import td.path.Vec2;

/**
 * One splash, for the board: from which pond, how far it wets, and since which tick.
 *
 * @param radius in board pixels
 */
public record SplashMark(Vec2 at, float radius, int from) implements LevelSpellMark {
}
