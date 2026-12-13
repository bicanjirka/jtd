package td.ui.render;

/**
 * The face of a clock over the Keeper as it winds itself forward: a flat dial of hours whose hands spin on.
 *
 * @param y      its middle
 * @param reach  how far its rim stands from its middle, in board pixels
 * @param turned how many times round its long hand has gone
 */
public record WindDialDraw(float x, float y, float reach, float turned, float alpha) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }

    /** It hangs before the body. */
    @Override
    public boolean floatsBefore() {
        return true;
    }
}
