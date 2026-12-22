package td.ui.render;

import java.util.List;

/**
 * The slag the Molten Core left behind it: a puddle at each place it spilled one.
 *
 * @param cell how wide a cell is, in board pixels, which its puddles are sized by
 */
public record ColossusSlagDraw(List<Puddle> puddles, int cell) implements ColossusBossDraw {

    /** How many shapes a puddle can have: the even ones broad, the odd ones splashes. */
    public static final int SHAPES = 6;

    public ColossusSlagDraw {
        puddles = List.copyOf(puddles);
    }

    /**
     * One puddle.
     *
     * @param shape  which of the {@link #SHAPES} it has
     * @param welled how far it has welled up from under the core, 0 to 1
     * @param heat   how hot it still is, 1 to 0
     * @param shows  how much of it has yet to sink away, 1 to 0
     */
    public record Puddle(float x, float y, int shape, float welled, float heat, float shows) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
