package td.ui.render;

/**
 * An Air Strike plane's shadow on the ground at {@code x}, {@code y} in board pixels, nose along {@code heading} in
 * radians, {@code span} pixels from wingtip to wingtip: under what stands, while the plane flies over it.
 */
public record PlaneShadowDraw(float x, float y, float heading, float span) implements ProjectileDraw {
}
