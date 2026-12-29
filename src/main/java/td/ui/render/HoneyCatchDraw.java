package td.ui.render;

/**
 * One body standing in the lip of a wall of honey, the honey up round its feet, as far as the lip reaches and no further.
 *
 * @param carried whether the honey carries it, so that nothing else draws the body
 * @param turned  how far it leans, in radians
 * @param sunk    how far the honey is up round it, 0 to 1
 * @param edge    where the lip ends in the east, in board pixels
 * @param front   how far down the lip has come
 */
public record HoneyCatchDraw(EnemyBodyDraw body, boolean carried, double turned, double sunk, float edge, float front, float cell)
        implements LevelSpellDraw {
}
