package td.ui.render;

/**
 * The great shield of the Grandmaster in pieces, falling from where he held it and lying there until they are gone.
 *
 * @param y       his foot as it broke
 * @param radius  his body's, in board pixels
 * @param heading the way he went then, in radians
 * @param share   how far through it is, 0 to 1
 */
public record GrandmasterShieldDraw(float x, float y, float radius, double heading, float share) implements GrandmasterBossDraw {

    /** When the last of them has landed. */
    public static final float LANDS = 0.42f;

    @Override
    public DrawHeight drawHeight() {
        return this.share < LANDS ? DrawHeight.LOW_AIR : DrawHeight.GROUND;
    }
}
