package td.ui.render;

/**
 * The Untouchable as it falls, cut through.
 *
 * @param body  how it stood
 * @param reach how far its halves and what is left of it lie
 * @param share how far its fall has run, 0 to 1
 */
public record UntouchableFallDraw(EnemyBodyDraw body, float reach, float share) implements UntouchableBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
