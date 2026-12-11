package td.ui.render;

/**
 * The shield on the Blackout, whose foot is at {@code y}.
 *
 * @param strength how much of it is left, 0 to 1
 * @param flash    how bright a hit on it flares, 0 to 1
 */
public record BlackoutShieldDraw(float x, float y, float height, float strength, float flash) implements BlackoutBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
