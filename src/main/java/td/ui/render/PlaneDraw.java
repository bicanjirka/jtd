package td.ui.render;

/**
 * An Air Strike's plane over {@code x}, {@code y} on the ground in board pixels, where its shadow lies, nose along
 * {@code heading} in radians, {@code span} pixels from wingtip to wingtip, drawn {@code high} pixels up the board from
 * its shadow; {@code shown} 0..1 of it seen, less where it comes in or goes out over the board's near edge.
 */
public record PlaneDraw(float x, float y, float heading, float span, float high, float shown) implements ProjectileDraw {

    /** How high the plane flies, in cells: where the shells it lets go start their fall. */
    public static final float HIGH_CELLS = 1.4f;
}
