package td.ui.render;

/**
 * A horn's tip broken off as a charge was stopped, lying round ({@code x, y}) where it fell.
 *
 * @param turn which way it lies, in radians
 * @param size how long it is, in board pixels
 */
public record MinotaurHornDraw(float x, float y, float turn, float size) implements MinotaurBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
