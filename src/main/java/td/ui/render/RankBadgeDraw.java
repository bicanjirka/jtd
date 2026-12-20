package td.ui.render;

/**
 * A rank badge over a live enemy, upright whatever the body's facing; a grunt has none.
 *
 * @param x      the badge's centre as the row is laid out, at its signs' size at 1x
 * @param y      the badge's centre as the row is laid out
 * @param rowX   the row's centre, about which the painter draws it at its signs' size on screen
 * @param height its height in board pixels before the painter raises it to a symbol's least size on screen; the same
 *               on every enemy
 * @param share  how much of that height this badge takes
 * @param alpha  {@code 1} in full view, fading with a cloaked body
 */
public record RankBadgeDraw(RankBadge badge, float x, float y, float rowX, float height, float share, float alpha) implements EnemyOverlayDraw {

    /** The same, {@code share} as strong. */
    public RankBadgeDraw faded(float share) {
        return share >= 1f ? this : new RankBadgeDraw(this.badge, this.x, this.y, this.rowX, this.height, this.share, this.alpha * share);
    }
}
