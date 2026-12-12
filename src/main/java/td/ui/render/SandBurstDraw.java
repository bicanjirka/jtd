package td.ui.render;

/**
 * A small burst of sand where a lane comes onto the board, as the Keeper calls a pack in there: grains thrown up and
 * out that settle round the spot.
 *
 * @param reach how far the grains are thrown, in board pixels
 * @param share how far it has run, 0 as it is thrown to 1 once settled
 */
public record SandBurstDraw(float x, float y, float reach, float share, float alpha) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
