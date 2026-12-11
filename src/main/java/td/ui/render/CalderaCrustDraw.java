package td.ui.render;

/**
 * The plates of crust that stand round the Caldera, or those of them in one layer.
 *
 * @param x       the middle of their ring across
 * @param y       the middle of their ring's foot up and down
 * @param radius  what the plates measure themselves by: how far what wraps the body reaches
 * @param heading the way the boss faces, in radians: the plates leave it a gap there
 * @param open    how far they have folded out, 0 closed over it to 1 flat on the ground, a little past it as they swing
 * @param risen   how far they have grown out of the ground, 0 to 1
 * @param cold    how frosted they are, 0 to 1
 * @param erupted whether they are the fangs it grows once it has erupted
 * @param alpha   {@code 1} in full view
 */
public record CalderaCrustDraw(Layer layer, float x, float y, float radius, double heading, float open, float risen,
                               float cold, boolean erupted, float alpha) implements CalderaBossDraw {

    /** Where a plate is: standing behind the boss or before it, or lying round it with all the others. */
    public enum Layer { BEHIND, BEFORE, LYING }

    @Override
    public DrawHeight drawHeight() {
        return this.layer == Layer.BEFORE ? DrawHeight.STANDING : DrawHeight.GROUND;
    }
}
