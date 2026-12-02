package td.ui.render;

/**
 * A small struck-out speech mark over an enemy that cannot cast, {@code size} pixels wide.
 *
 * @param swell how much larger it shows than its size, for a moment as the silence lands
 */
public record SilenceMarkDraw(float x, float y, float size, float swell, float alpha) implements EnemyOverlayDraw {
}
