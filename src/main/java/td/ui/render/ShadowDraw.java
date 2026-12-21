package td.ui.render;

/**
 * The Sundial's shadow, or the moon's opposite it, from its stone along {@code headingRadians}, {@code reach} long, in
 * the band of lit ground round it, faded by {@code alpha}; {@code cellPixels} is a cell's size on the board.
 * {@code yesterday}, 0..1, is how far it has taken Yesterday's colour, whole through a day Yesterday turns its sun
 * back and crossing over at that day's ends.
 */
public record ShadowDraw(float originX, float originY, float headingRadians, float reach, float cellPixels,
                         float alpha, boolean moon, float yesterday) implements TowerEffectDraw {
}
