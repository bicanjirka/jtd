package td.ui.render;

/**
 * A sagging cord of honey from a feeder tied to the Warden's seal at ({@code fromX, fromY}) to the pool on the
 * shell at ({@code toX, toY}), long drops running down it to her as it feeds her.
 *
 * @param bow   how far its middle bows out to its side, in board pixels: another for each of
 *              several, so the cords of feeders in file behind her hang one outside the next
 * @param drawn how far it has run out to her, 0 to 1 whole
 * @param flow  how far each drop has run towards the next one's place, 0 to 1
 * @param cut   how far a cut cord has whipped back towards the feeder and gone dark, 0 while it holds to 1 gone
 */
public record WardenCordDraw(float fromX, float fromY, float toX, float toY, float bow, float drawn, float flow, float cut, float alpha)
        implements WardenBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.SIGNAL;
    }
}
