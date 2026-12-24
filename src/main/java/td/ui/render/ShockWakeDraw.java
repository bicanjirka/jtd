package td.ui.render;

/**
 * The wake of a shot that strikes everyone near its line, {@code wide} pixels to each side of its way from ({@code fromX},
 * {@code fromY}) to ({@code toX}, {@code toY}): a cone behind the shot, which is {@code flown} 0..1 of the way there, and
 * {@code after} 0..1 since it landed. Only one that {@code struck} claps, as one that missed hurt nobody along it.
 */
public record ShockWakeDraw(float fromX, float fromY, float toX, float toY, float wide, float flown, float after,
                            boolean struck, float cellPixels) implements RifleShotDraw {
}
