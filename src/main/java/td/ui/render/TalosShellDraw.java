package td.ui.render;

/**
 * Talos's bronze shell thrown from ({@code fromX, fromY}) on a high arc over the maze to land at ({@code toX, toY}).
 *
 * @param size  how wide the shell is, in board pixels
 * @param flown how far through its flight it is, 0 to 1; 1 once it lies where it landed
 * @param heat  how hot its bronze still is, in steps from 1 down to 0 cooled
 */
public record TalosShellDraw(float fromX, float fromY, float toX, float toY, float size, float flown, float heat) implements TalosBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return this.flown < 1f ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
