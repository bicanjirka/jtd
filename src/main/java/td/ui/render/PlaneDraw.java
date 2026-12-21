package td.ui.render;

/**
 * An Air Strike's plane at {@code x}, {@code y} in board pixels, nose along {@code heading} in radians, {@code span}
 * pixels from wingtip to wingtip; its shadow falls {@code high} pixels below it on the ground.
 */
public record PlaneDraw(float x, float y, float heading, float span, float high) implements ProjectileDraw {
}
