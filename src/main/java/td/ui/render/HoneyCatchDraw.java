package td.ui.render;

/**
 * One body standing in the lip of a wall of honey, the honey up round its feet.
 *
 * @param carried whether the honey carries it, so that nothing else draws the body
 * @param turned  how far it leans, in radians
 * @param sunk    how far the honey is up round it, 0 to 1
 */
public record HoneyCatchDraw(EnemyBodyDraw body, boolean carried, double turned, double sunk, float cell) implements LevelSpellDraw {
}
