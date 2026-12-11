package td.ui.render;

/**
 * A thread of gold from a feeder at ({@code fromX, fromY}) to the Warden it fed at ({@code toX, toY}).
 *
 * @param strength how bright it is, 1 as it is spun to 0 gone
 */
public record WardenThreadDraw(float fromX, float fromY, float toX, float toY, float strength) implements WardenBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
