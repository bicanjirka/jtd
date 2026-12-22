package td.ui.render;

/** A tower leaving its cell, sold: {@code tower} as it stood, and {@code progress}, which runs 0 to 1 as it goes. */
public record TowerDepartDraw(TowerSpriteDraw tower, float progress) implements TowerLifeDraw {
}
