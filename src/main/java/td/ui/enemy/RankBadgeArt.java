package td.ui.enemy;

import td.ui.paint.GlyphShapes;
import td.ui.paint.MarkerLooks;
import td.ui.render.MarkerLook;
import td.ui.render.RankBadge;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.util.Optional;

/** Paints a rank badge centred on the origin, as it stands above an enemy on the board and on its sheet. */
public final class RankBadgeArt {

    /** How far apart a badge's two chevrons sit, as a share of its size. */
    private static final float RANK_BADGE_CHEVRON_SPACING = 1f;
    private static final float RANK_BADGE_CHEVRON_RISE = 0.4f;
    private static final float RANK_BADGE_CHEVRON_STROKE = 0.32f;

    private RankBadgeArt() {
    }

    /** A rank badge centred on the origin, as above an enemy on the board. */
    public static void paint(Graphics2D g2, RankBadge badge, float badgeSize) {
        color(badge).ifPresent(g2::setColor);
        AffineTransform save = g2.getTransform();
        switch (badge) {
            case ONE_CHEVRON -> paintRankChevron(g2, badgeSize);
            case TWO_CHEVRON -> {
                float spacing = badgeSize * RANK_BADGE_CHEVRON_SPACING;
                g2.translate(0, -spacing / 2);
                paintRankChevron(g2, badgeSize);
                g2.translate(0, spacing);
                paintRankChevron(g2, badgeSize);
            }
            case STAR -> g2.fill(GlyphShapes.starShape(5, badgeSize, badgeSize * 0.45f));
            case SKULL -> g2.fill(GlyphShapes.skullShape(badgeSize));
            case NONE -> {
            }
        }
        g2.setTransform(save);
    }

    /** The colour a rank badge is drawn in; a grunt has no badge. */
    public static Optional<Color> color(RankBadge badge) {
        return look(badge).map(MarkerLooks::color);
    }

    private static Optional<MarkerLook> look(RankBadge badge) {
        return switch (badge) {
            case ONE_CHEVRON, TWO_CHEVRON -> Optional.of(MarkerLook.RANK_CHEVRON);
            case STAR -> Optional.of(MarkerLook.RANK_ELITE);
            case SKULL -> Optional.of(MarkerLook.RANK_BOSS);
            case NONE -> Optional.empty();
        };
    }

    /** An open stroke: a filled arrowhead is the loudest mark on a board, and two of them merge into one. */
    private static void paintRankChevron(Graphics2D g2, float size) {
        GeneralPath chevron = new GeneralPath();
        chevron.moveTo(-size, size * RANK_BADGE_CHEVRON_RISE);
        chevron.lineTo(0, -size * RANK_BADGE_CHEVRON_RISE);
        chevron.lineTo(size, size * RANK_BADGE_CHEVRON_RISE);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(size * RANK_BADGE_CHEVRON_STROKE));
        g2.draw(chevron);
        g2.setStroke(stroke);
    }
}
