package td.ui.render;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A board visual with its place in the paint order: its height and its foot, the screen row of the ground it stands
 * on. What lies flat keeps the order it was built in, so a mark never flickers over its neighbour.
 */
public record PlacedDraw(DrawHeight height, float foot, BoardDraw draw) {

    /**
     * How much of a body's size its footing reaches nearer the eye: enough that the larger of two on one row is the
     * nearer, with all that is laid on it, and too little to bring it before one that stands visibly nearer.
     */
    private static final float FOOTING_SHARE = 0.03f;
    /** How far beyond the board's top edge a lane begins or ends, and an enemy there is not seen yet. */
    private static final float EDGE_CELLS = 0.5f;
    /** The low bits of a draw's number hold its place in the list. */
    private static final int PLACE_BITS = 28;
    private static final long PLACE_MASK = (1L << PLACE_BITS) - 1;

    public static PlacedDraw of(BoardDraw draw, float foot) {
        DrawHeight height = DrawHeight.of(draw);
        return new PlacedDraw(height, height == DrawHeight.GROUND ? 0f : foot, draw);
    }

    /**
     * It, on cells of {@code scale}, shown as far as what it belongs to has come onto the board over the top edge; what lies
     * flat stays as it is, since none of it shows beyond the edge.
     */
    public PlacedDraw overEdge(int scale) {
        if (this.foot >= 0f || this.height == DrawHeight.GROUND) {
            return this;
        }
        return new PlacedDraw(this.height, this.foot, new EdgeDraw(this.draw, Math.max(0f, 1f + this.foot / (EDGE_CELLS * scale))));
    }

    /** The row a body {@code size} big that stands at {@code foot} is painted at, and all that belongs to it. */
    public static float rowOf(float foot, float size) {
        return foot + FOOTING_SHARE * size;
    }

    /**
     * {@code placed} in paint order, ties in the order they were built in. Sorted as plain numbers, each the draw's
     * height, its foot and its place in the list: a frame holds too many draws to compare them as objects.
     */
    public static List<BoardDraw> inOrder(List<PlacedDraw> placed) {
        long[] order = new long[placed.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = placed.get(i).rank() << PLACE_BITS | i;
        }
        Arrays.sort(order);
        List<BoardDraw> draws = new ArrayList<>(order.length);
        for (long number : order) {
            draws.add(placed.get((int) (number & PLACE_MASK)).draw);
        }
        return draws;
    }

    /** Its height, then its foot: a number that grows as {@link Float#compare} orders feet. */
    private long rank() {
        int bits = Float.floatToIntBits(this.foot);
        // A negative float's bits grow as it falls, so they are turned round and put below the positive ones.
        int ordered = bits < 0 ? ~bits : bits ^ Integer.MIN_VALUE;
        return (long) this.height.ordinal() << Integer.SIZE | Integer.toUnsignedLong(ordered);
    }
}
