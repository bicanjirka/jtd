package td.ui.render;

/**
 * The line a cut takes from ({@code fromX, fromY}) through the tower at ({@code x, y}) and on.
 *
 * @param reach  how far past the tower it runs
 * @param threat how near the cut is, 0 to 1
 * @param struck how far the cut has run, 0 to 1; 0 before it
 * @param left   how much of it is still open, 1 to 0
 */
public record TowerSeamDraw(float fromX, float fromY, float x, float y, float reach, float threat, float struck, float left)
        implements TowerLifeDraw {
}
