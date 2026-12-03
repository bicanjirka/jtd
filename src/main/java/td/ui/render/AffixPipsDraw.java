package td.ui.render;

import java.util.List;

/**
 * One pip per affix over a live enemy, in the order its script wrote them, upright and beside its rank badge.
 *
 * @param x      the first pip's centre as the row is laid out, at its signs' size at 1x
 * @param y      every pip's centre as the row is laid out
 * @param rowX   the row's centre, about which the painter draws it at its signs' size on screen
 * @param height a full pip's height in board pixels before the painter raises it to a symbol's least size on screen,
 *               the badge's
 * @param share  what a pip keeps of a full one's height on screen, smaller over a small body
 * @param step  from one pip's centre to the next
 * @param alpha {@code 1} in full view, fading with a cloaked body
 */
public record AffixPipsDraw(float x, float y, float rowX, float height, float share, float step, float alpha, List<AffixPip> affixes)
        implements EnemyOverlayDraw {
}
