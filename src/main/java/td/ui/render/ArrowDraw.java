package td.ui.render;

/**
 * A bowman's arrow: {@code x, y} is its point on the ground, where its shadow lies, and its tip is drawn {@code lift}
 * pixels above it.
 *
 * @param heading where it points on the screen, in radians
 * @param seen    how much of its length shows from above, 0 to 1
 * @param shade   how strong its shadow is, 0 to 1
 * @param stuck   how far it has gone since it struck, 0 to 1; negative while it flies
 */
public record ArrowDraw(float x, float y, float lift, double heading, float seen, float shade, float stuck, float cell)
        implements ProjectileDraw {
}
