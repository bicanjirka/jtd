package td.ui.enemy;

import td.ui.paint.MarkerLooks;
import td.ui.paint.Symbols;
import td.ui.render.MarkerLook;
import td.ui.render.RankBadge;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Optional;

/**
 * Paints a rank badge centred on the origin, as it stands above an enemy on the board and on its sheet: a flat symbol
 * in its own light, one chevron, two, a star, a crown with its jewel, a Boss's horned skull.
 */
public final class RankBadgeArt {

    /** A symbol's height against the badge's size, which is half its width. */
    private static final float HEIGHT_PER_SIZE = 1.9f;

    private RankBadgeArt() {
    }

    /** A rank badge centred on the origin, as above an enemy on the board. */
    public static void paint(Graphics2D g2, RankBadge badge, float badgeSize) {
        color(badge).ifPresent(metal -> Symbols.rank(g2, step(badge), metal, 0f, 0f, badgeSize * HEIGHT_PER_SIZE));
    }

    /** A rank badge {@code height} tall centred on the origin. */
    static void paintOfHeight(Graphics2D g2, RankBadge badge, float height) {
        paint(g2, badge, height / HEIGHT_PER_SIZE);
    }

    /** The colour a rank badge is drawn in; a grunt has no badge. */
    public static Optional<Color> color(RankBadge badge) {
        return look(badge).map(MarkerLooks::color);
    }

    private static int step(RankBadge badge) {
        return switch (badge) {
            case NONE -> 0;
            case ONE_CHEVRON -> 1;
            case TWO_CHEVRON -> 2;
            case STAR -> 3;
            case CROWN -> 4;
            case SKULL -> 5;
        };
    }

    private static Optional<MarkerLook> look(RankBadge badge) {
        return switch (badge) {
            case ONE_CHEVRON, TWO_CHEVRON -> Optional.of(MarkerLook.RANK_CHEVRON);
            case STAR -> Optional.of(MarkerLook.RANK_ELITE);
            case CROWN -> Optional.of(MarkerLook.RANK_CHAMPION);
            case SKULL -> Optional.of(MarkerLook.RANK_BOSS);
            case NONE -> Optional.empty();
        };
    }
}
