package td.ui.render;

/**
 * The beam a lamp at ({@code x}, {@code y}) throws over the board.
 *
 * @param radians  where it points
 * @param reach    how far it reaches
 * @param strength how bright it is, 0 to 1
 * @param overhead whether it passes over what stands on the board, not over the ground alone
 */
public record BlackoutBeamDraw(int lamp, float x, float y, double radians, float reach, float strength, boolean overhead)
        implements BlackoutBossDraw {

    public BlackoutBeamDraw over() {
        return new BlackoutBeamDraw(this.lamp, this.x, this.y, this.radians, this.reach, this.strength, true);
    }

    @Override
    public DrawHeight drawHeight() {
        return this.overhead ? DrawHeight.LOW_AIR : DrawHeight.GROUND;
    }
}
