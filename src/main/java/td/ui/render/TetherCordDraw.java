package td.ui.render;

/**
 * One hold of the Tether: a cord from the tear it hangs from at {@code anchorX}, {@code anchorY} to a loop of half-width
 * {@code loop} round the foot of what it holds at {@code x}, {@code y}, in board pixels. It lies on the ground, so what
 * it holds stands over its loop.
 *
 * @param onTower whether it drives a tower rather than holds an enemy
 * @param run     how far the cord has run out of the tear as it is cast, 0 to 1
 * @param left    the share of its time left, 1 as it is cast
 * @param release how far it has let go in its last moment, 0 to 1
 * @param seconds its time so far on the tick clock
 * @param cell    a cell, in board pixels
 */
public record TetherCordDraw(float x, float y, float anchorX, float anchorY, float loop, boolean onTower, float run,
                             float left, float release, float seconds, float cell) implements LevelSpellDraw {
}
