package td.ui.render;

/**
 * A small burst of sand where a lane comes onto the board, as the Keeper calls a pack in there: grains thrown up and
 * out that settle round the spot.
 *
 * @param reach how far the grains are thrown, in board pixels
 * @param share how far it has run, 0 as it is thrown to 1 once settled
 * @param place where it breaks up, to what stands there
 */
public record SandBurstDraw(float x, float y, float reach, float share, Place place, float alpha) implements KeeperBossDraw {

    /** Where its sheet of sand rises. */
    public enum Place {
        /** Over what lands there. */
        OVER,
        /** Behind what stands there, as one heap. */
        BEHIND,
        /** Behind what comes in there and out to its sides, so it is seen past a large body. */
        ROUND
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
