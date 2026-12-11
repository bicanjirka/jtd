package td.ui.render;

/** A pool of a lamp's light on the ground. */
public record BlackoutLightDraw(int lamp, float x, float y, float radius, float strength) implements BlackoutBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
