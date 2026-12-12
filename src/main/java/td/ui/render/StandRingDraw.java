package td.ui.render;

/**
 * A ring of sand grains on the ground round the place the Keeper is bound for, closing on it as the Keeper nears: a
 * flat signal, in its own light.
 *
 * @param reach how far out the ring lies now, in board pixels
 * @param near  how near the Keeper is, 0 far to 1 there: the grains brighten as it comes
 */
public record StandRingDraw(float x, float y, float reach, float near, float seconds, float alpha) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
