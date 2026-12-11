package td.ui.render;

/**
 * The plan of a wall on the ground under the Citadel, a line of light.
 *
 * @param x      its middle across
 * @param y      its middle up and down
 * @param radius how far out its corners are
 * @param drawn  how much of it is drawn, 0 to 1, from its far side round both ways
 */
public record CitadelPlanDraw(float x, float y, float radius, float drawn, boolean last, float strength) implements CitadelBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
