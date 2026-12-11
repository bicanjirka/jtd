package td.ui.render;

/**
 * One of the masses the Monolith's stones fall into once it is taken, dragged down its course into the mouth at its end.
 *
 * @param x     its middle across
 * @param y     its middle up and down
 * @param size  how long it is
 * @param turn  how it lies, in radians
 * @param shape which of the shapes of a mass it is
 */
public record MonolithMassDraw(float x, float y, float size, float turn, int shape, float alpha) implements MonolithBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
