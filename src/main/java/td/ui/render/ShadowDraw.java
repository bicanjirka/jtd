package td.ui.render;

/**
 * The Sundial's shadow, or the moon's opposite it, from its stone along {@code headingRadians}, {@code reach} long, in
 * the band of lit ground round it, faded by {@code alpha}; {@code cellPixels} is a cell's size on the board. Shadows
 * that turn {@code backward} on a day Yesterday turns their sun point apart from those that do not.
 */
public record ShadowDraw(float originX, float originY, float headingRadians, float reach, float cellPixels,
                         float alpha, boolean moon, boolean backward) implements TowerEffectDraw {
}
