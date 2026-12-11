package td.ui.render;

/**
 * A piece of the Caldera's fire.
 *
 * @param x       its crater across, or for what lies on the ground its foot
 * @param y       the same, up and down
 * @param reach   how far the piece goes at its most, in board pixels
 * @param heading the way the boss faces, in radians
 * @param share   how far along the piece is, from 0 to 1
 * @param seconds the wall clock
 * @param alpha   {@code 1} in full view
 */
public record CalderaDraw(Piece piece, float x, float y, float reach, double heading, float share, float seconds,
                          float alpha) implements CalderaBossDraw {

    /** What burns. */
    public enum Piece {
        /** Cracks of lava in the ground round it. */
        FISSURES,
        /** The lava it stands in once it has erupted. */
        LAKE,
        /** What it threw off as it erupted, burning where it fell. */
        WRECK,
        /** The light that breaks out along the ground as its crust opens. */
        BURST,
        /** The ring its crust beats out of the ground as it shuts. */
        SLAM,
        /** The fire that stands in its crater once it has erupted. */
        FIRE,
        /** The smoke that trails from its crater. */
        SMOKE,
        /** The core that blazes through its crust where a freeze splits it. */
        CORE,
        /** The light that breaks out of it as it gathers itself. */
        RAYS,
        /** The fire it throws up as it erupts, with its crust and its lava flying out of it. */
        ERUPTION
    }

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            case FISSURES, LAKE, WRECK, BURST, SLAM -> DrawHeight.GROUND;
            case SMOKE, FIRE -> DrawHeight.STANDING;
            case CORE -> DrawHeight.LOW_AIR;
            case RAYS, ERUPTION -> DrawHeight.HIGH_AIR;
        };
    }
}
