package td.ui.render;

/**
 * What a tower lays on the ground round its foot: its range when selected, and its shadow when {@code castsShadow},
 * while the shadow moves; a settled tower's shadow lies in the ground's kept picture instead.
 */
public record TowerGroundDraw(TowerSpriteDraw sprite, boolean castsShadow) implements BoardDraw {
}
