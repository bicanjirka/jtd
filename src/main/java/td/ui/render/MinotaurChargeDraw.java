package td.ui.render;

/**
 * The crack of the wall the Minotaur charges, round ({@code x, y}), glowing the more the faster it runs, dust falling
 * from it, and a faint trace along the straight it runs, from ({@code fromX, fromY}) to the crack.
 *
 * @param towardX which way the crack faces the run, with {@code towardY}
 * @param glow    how bright the crack glows, in steps from 0 (dark) to {@link #GLOW_STEPS}
 * @param motes   how many motes of dust fall from it
 * @param fallen  how far the dust has fallen, a share of one fall, following the distance the Minotaur ran
 * @param trace   how strong the trace is, 0 for none
 */
public record MinotaurChargeDraw(float x, float y, int towardX, int towardY, int glow, int motes, float fallen, float fromX,
                                 float fromY, float trace) implements MinotaurBossDraw {

    /** The most steps of glow; each is a glow of a fixed size, so each is kept once. */
    public static final int GLOW_STEPS = 4;
    /** The most motes of dust. */
    public static final int MOST_MOTES = 12;

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
