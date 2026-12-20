package td.ui.enemy;

import td.ui.paint.MarkerLooks;
import td.ui.paint.Pictogram;
import td.ui.paint.PictogramCatalogue;
import td.ui.paint.Stamps;
import td.ui.paint.Symbols;
import td.ui.paint.TermIconPainter;
import td.ui.render.AffixPip;
import td.ui.render.AffixPipsDraw;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.MarkerLook;
import td.ui.render.MissMarkDraw;
import td.ui.render.RankBadgeDraw;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;

/**
 * Paints the signals over an enemy, as symbols flat in their own light: its rank badge, affix pips and bars, and a dodged
 * hit's moment beside it.
 */
final class EnemyMarkPainter {

    /** The pictogram on a pip, as a share of its width, and the strength dots under it. */
    private static final double PIP_MARK_SHARE = 0.62;
    private static final double PIP_MARK_LIFT = 0.07;
    private static final double STRENGTH_DOT_RADIUS = 0.065;
    private static final double STRENGTH_DOT_STEP = 0.2;
    private static final double STRENGTH_DOT_Y = 0.3;
    private static final Color PIP_INK = new Color(0xf4f6f2);
    /** Pip heights are kept in quarters of a board pixel. */
    private static final float HEIGHT_STEPS = 4f;
    /** Room round a pip's coin for its shadow and its strength dots. */
    private static final float PIP_REACH = 0.7f;

    private record PipLook(String affix, int dots, int heightSteps) {
    }

    void paintMissMark(Graphics2D g2, MissMarkDraw miss) {
        HitMomentArt.miss(g2, miss);
    }

    /** Drawn upright above the body, never rotated with it, its row kept on the bottom it was laid out on. */
    void paintRankBadge(Graphics2D g2, RankBadgeDraw badge) {
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(badge.alpha(), 0f, 1f)));
        AffineTransform save = g2.getTransform();
        float laidOut = BeltDetail.laidOut(badge.height());
        float height = BeltDetail.onScreen(badge.height(), Symbols.zoomOf(g2));
        g2.translate(badge.rowX() + (badge.x() - badge.rowX()) * height / laidOut, badge.y() + (laidOut - height * badge.share()) / 2f);
        RankBadgeArt.paintOfHeight(g2, badge.badge(), height * badge.share());
        g2.setTransform(save);
        g2.setComposite(composite);
    }

    /** Each pip a coin of the affix colour with its affix's pictogram on it, so the shape alone tells them apart. */
    void paintAffixPips(Graphics2D g2, AffixPipsDraw pips) {
        Composite composite = g2.getComposite();
        if (pips.alpha() < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(pips.alpha(), 0f, 1f)));
        }
        float laidOut = BeltDetail.laidOut(pips.height());
        float full = BeltDetail.onScreen(pips.height(), Symbols.zoomOf(g2));
        float kept = full / laidOut;
        int heightSteps = Math.max(1, Math.round(full * pips.share() * HEIGHT_STEPS));
        float h = heightSteps / HEIGHT_STEPS;
        float first = pips.rowX() + (pips.x() - pips.rowX()) * kept;
        float y = pips.y() + (laidOut - full) / 2f;
        for (int i = 0; i < pips.affixes().size(); i++) {
            AffixPip pip = pips.affixes().get(i);
            String key = pip.affix().key();
            Stamps.paint(g2, new PipLook(key, pip.notches(), heightSteps), first + i * pips.step() * kept, y,
                    h * PIP_REACH + 1, g -> {
                        g.scale(h, h);
                        drawPip(g, key, pip.notches());
                    });
        }
        g2.setComposite(composite);
    }

    /** A pip in its unit box: the coin, the affix's mark in light ink, and its strength dots. */
    private static void drawPip(Graphics2D u, String affix, int dots) {
        Color coin = MarkerLooks.color(MarkerLook.AFFIXED);
        Symbols.solid(u, new Ellipse2D.Double(-0.5, -0.5, 1, 1), coin);
        PictogramCatalogue.of(affix).ifPresent(art -> {
            Graphics2D mark = (Graphics2D) u.create();
            try {
                double side = PIP_MARK_SHARE;
                mark.translate(-side / 2, -side / 2 - (dots > 0 ? PIP_MARK_LIFT : 0));
                mark.scale(side / Pictogram.UNIT, side / Pictogram.UNIT);
                TermIconPainter.paintLayers(mark, art, PIP_INK, coin);
            } finally {
                mark.dispose();
            }
        });
        u.setColor(PIP_INK);
        for (int n = 0; n < dots; n++) {
            double x = (n - (dots - 1) / 2.0) * STRENGTH_DOT_STEP;
            u.fill(new Ellipse2D.Double(x - STRENGTH_DOT_RADIUS, STRENGTH_DOT_Y - STRENGTH_DOT_RADIUS, STRENGTH_DOT_RADIUS * 2,
                    STRENGTH_DOT_RADIUS * 2));
        }
    }

    void paintEnemyBars(Graphics2D g2, EnemyBarsDraw bars) {
        EnemyBarArt.paint(g2, bars);
    }
}
