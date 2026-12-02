package td.ui.render;

/** A tower leaving its cell, sold or replaced: {@code progress} runs 0 to 1 as it goes. */
public record TowerDepartDraw(TowerLook look, int tier, float x, float y, float progress) implements TowerLifeDraw {
}
