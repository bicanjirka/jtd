package td.ui.render;

/**
 * The ground a shot struck along, {@code wide} pixels to each side of the line from ({@code fromX}, {@code fromY}) to
 * ({@code toX}, {@code toY}), {@code progress} 0..1 after it landed.
 */
public record ShotLaneDraw(float fromX, float fromY, float toX, float toY, float wide, float progress, float cellPixels)
        implements RifleShotDraw {
}
