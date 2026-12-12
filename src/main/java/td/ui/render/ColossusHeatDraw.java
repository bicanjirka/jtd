package td.ui.render;

/**
 * A line of heat run along the lane that crosses where the Iron Colossus will stop next, from the crossing toward the
 * exit its squad will run for, through the first {@code count} of ({@code xs}, {@code ys}), and that exit glowing.
 *
 * @param reach how far the line has run from the crossing toward the exit, 0 to 1
 * @param heat  how strongly it shows, 0 to 1
 * @param glow  the exit's glow, in board pixels across
 */
public record ColossusHeatDraw(float[] xs, float[] ys, int count, float reach, float heat, float glow) implements ColossusBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
