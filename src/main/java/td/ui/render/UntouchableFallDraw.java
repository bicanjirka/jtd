package td.ui.render;

/**
 * The Untouchable as it falls, cut through.
 *
 * @param body  how it stood
 * @param reach how far its halves and what is left of it lie
 * @param share how far its fall has run, 0 to 1
 */
public record UntouchableFallDraw(EnemyBodyDraw body, float reach, float share) implements UntouchableBossDraw {

    /** By the share of its fall: its doubles have joined it, the cut is through, and its halves have slid apart. */
    public static final float JOINED = 0.15f;
    public static final float CLEFT = 0.28f;
    public static final float SLID = 0.48f;
    /** The angle of the cut its halves slide along. */
    public static final double CUT_ANGLE = -0.42;

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
