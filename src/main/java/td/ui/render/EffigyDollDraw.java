package td.ui.render;

/**
 * An Effigy's doll, hovering by the enemy it binds, whose ground point is {@code x, y}: {@code alpha} opaque as it
 * ends; {@code scale} is a cell in pixels.
 */
public record EffigyDollDraw(float x, float y, float alpha, int scale) implements SpellDraw {
}
