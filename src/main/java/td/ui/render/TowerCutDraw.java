package td.ui.render;

/**
 * A tower cut through and gone dark.
 *
 * @param left how much of the cut is still open, 1 to 0
 */
public record TowerCutDraw(TowerSpriteDraw sprite, float left) implements TowerLifeDraw {
}
