package td.ui.render;

import java.util.List;

/**
 * The mouth at the end of the Monolith's course as it is taken back: the crust round it breaks open, the stones the rift
 * left are dragged down into it one after another, and new crust closes behind them in the light of the ground they open.
 *
 * @param x       the mouth's middle across
 * @param y       its middle up and down
 * @param radius  how far out the crust breaks
 * @param cell    a cell, in board pixels
 * @param seconds how long ago it was killed: every step of the fall goes by it
 * @param mouth   how far the mouth itself reaches, before the crust round it is gone
 */
public record MonolithRiftDraw(float x, float y, float radius, float cell, float seconds, float mouth, List<Stone> stones)
        implements MonolithBossDraw {

    public MonolithRiftDraw {
        stones = List.copyOf(stones);
    }

    /**
     * One of the stones, floating {@code lift} over the ground at ({@code x}, {@code y}).
     *
     * @param number which of them it is, the first to be swallowed being 0
     * @param size   how tall it is
     * @param turn   how far it has turned over, in radians
     * @param down   how far it has gone down the hole, 0 to 1
     */
    public record Stone(int number, float x, float y, float lift, float size, float turn, float down) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
