package td.ui.render;

/**
 * A nova of ruby ice going out over the ground from ({@code centerX}, {@code centerY}), its edge {@code radius} pixels out:
 * what it has come to, it has struck. {@code unit} is a cell, and {@code tail} how much of what it drags behind it is there,
 * 1 for all: less as it leaves the board.
 */
public record IceFrontDraw(Layer layer, float centerX, float centerY, float radius, float unit, float tail)
        implements TowerEffectDraw {

    /** The front goes over what stands once it is this many cells out: until then it is at its own tower's foot. */
    private static final float CLEAR_OF_TOWER_CELLS = 2.5f;

    /** What lies on the ground, and the wave that goes over what stands on it. */
    public enum Layer { GROUND, WAVE }

    boolean coversWhatStands() {
        return this.layer == Layer.WAVE && this.radius > CLEAR_OF_TOWER_CELLS * this.unit;
    }
}
