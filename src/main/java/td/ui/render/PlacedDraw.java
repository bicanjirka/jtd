package td.ui.render;


import java.util.ArrayList;
import java.util.Comparator;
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
    private static final Comparator<PlacedDraw> ORDER = (a, b) -> {
        int byHeight = a.height.compareTo(b.height);
        return byHeight != 0 ? byHeight : Float.compare(a.foot, b.foot);
    };

    public static PlacedDraw of(BoardDraw draw, float foot) {
        DrawHeight height = DrawHeight.of(draw);
        return new PlacedDraw(height, height == DrawHeight.GROUND ? 0f : foot, draw);
    }

    /** The row a body {@code size} big that stands at {@code foot} is painted at, and all that belongs to it. */
    public static float rowOf(float foot, float size) {
        return foot + FOOTING_SHARE * size;
    }

    /** {@code placed} in paint order; a stable sort, so ties keep the order they were built in. */
    public static List<BoardDraw> inOrder(List<PlacedDraw> placed) {
        placed.sort(ORDER);
        List<BoardDraw> draws = new ArrayList<>(placed.size());
        for (PlacedDraw draw : placed) {
            draws.add(draw.draw);
        }
        return draws;
    }
}
