package td.ui.render;

/**
 * A sagging cord of amber beads from a Nurse tied to the Warden's seal at ({@code fromX, fromY}) to the shell at
 * ({@code toX, toY}), its beads running towards her as it feeds her.
 *
 * @param bow  how far its middle bows out to its side, in board pixels: one side or the other by its sign, so the cords
 *             of Nurses in file behind her fan out
 * @param flow how far each bead has run towards the next one's place, 0 to 1
 * @param cut  how far a cut cord has whipped back towards the Nurse and gone dark, 0 while it holds to 1 gone
 */
public record WardenCordDraw(float fromX, float fromY, float toX, float toY, float bow, float flow, float cut, float alpha)
        implements WardenBossDraw {

    /** The most beads a cord holds. */
    public static final int BEADS = 10;

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.SIGNAL;
    }
}
