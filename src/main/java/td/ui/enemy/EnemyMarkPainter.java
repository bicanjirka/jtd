package td.ui.enemy;

import td.term.Term;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Hud;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Pictogram;
import td.ui.paint.PictogramCatalogue;
import td.ui.paint.TermIconPainter;
import td.ui.render.AffixPip;
import td.ui.render.AffixPipsDraw;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyDotsDraw;
import td.ui.render.MarkerLook;
import td.ui.render.MissMarkDraw;
import td.ui.render.RankBadgeDraw;
import td.ui.render.SilenceMarkDraw;
import td.ui.render.TollMarkDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Paints the signals over an enemy: its rank badge, affix pips, bars, effect dots, the Toll ring, the Silence mark
 * and a dodged hit's "miss".
 */
final class EnemyMarkPainter {

    private static final float ENEMY_DOT_RADIUS = 1.3f;
    private static final float ENEMY_DOT_SPACING = 4.1f;
    /** Set on screen at the default window; below that zoom a bar shrinks with the board. */
    private static final float ENEMY_BAR_HEIGHT = 1.64f;
    private static final float ENEMY_BAR_GAP = 0.82f;
    private static final float ENEMY_BAR_TRACK_MARGIN = 0.82f;
    private static final Color ENEMY_BAR_TRACK = new Color(0, 0, 0, 191);
    private static final float BAR_MARK_RADIUS = 1.9f;
    private static final float BAR_MARK_GAP = 0.8f;
    private static final float BAR_MARK_STROKE = 0.7f;
    /** Opaque, so a pictogram's knock-outs read as holes rather than tinted ink. */
    private static final Color AFFIX_PIP_DISC = new Color(13, 14, 16);
    private static final float AFFIX_PIP_SYMBOL_SHARE = 0.8f;
    /** A tier notch sticks out of the disc's lower rim, these shares of its radius from the centre. */
    private static final float AFFIX_NOTCH_INNER = 0.85f;
    private static final float AFFIX_NOTCH_OUTER = 1.45f;
    private static final float AFFIX_NOTCH_WIDTH = 0.3f;
    private static final double AFFIX_NOTCH_SPREAD_RADIANS = Math.toRadians(34);
    private static final int TOLL_SEGMENT_DEGREES = 60;
    private static final int TOLL_SEGMENT_STEP = 72;
    private static final float TOLL_STROKE = 1.3f;
    private static final float TOLL_FULL_STROKE = 1.9f;
    private static final float TOLL_UNLIT_SHARE = 0.22f;
    private static final Color SILENCE_INK = new Color(0x0d0e10);
    private static final Font MISS_MARK_FONT = Hud.LABEL_FONT.deriveFont(10f);
    private static final String MISS_TEXT = "miss";
    private static final float MISS_MARK_RISE = 10f;
    private static final float MISS_MARK_GAP = 3f;

    /** A grey "miss" beside the enemy that dodged, rising a little as it fades. */
    void paintMissMark(Graphics2D g2, MissMarkDraw miss) {
        g2.setFont(MISS_MARK_FONT);
        g2.setColor(ColorAlpha.withAlpha(MarkerLooks.color(MarkerLook.MISS),
                Math.round((1f - miss.fadeProgress()) * 255f)));
        float baseline = miss.y() + g2.getFontMetrics().getAscent() / 2f - MISS_MARK_RISE * miss.fadeProgress();
        g2.drawString(MISS_TEXT, miss.x() + MISS_MARK_GAP, baseline);
    }

    /** Drawn upright above the body, never rotated with it. */
    void paintRankBadge(Graphics2D g2, RankBadgeDraw badge) {
        AffineTransform save = g2.getTransform();
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, badge.alpha()));
        g2.translate(badge.x(), badge.y());
        RankBadgeArt.paint(g2, badge.badge(), badge.size());
        g2.setComposite(composite);
        g2.setTransform(save);
    }

    /** Each pip a dark disc with its affix's pictogram in one colour, so the shape alone tells them apart. */
    void paintAffixPips(Graphics2D g2, AffixPipsDraw pips) {
        Color ink = ColorAlpha.scaleAlpha(MarkerLooks.color(MarkerLook.AFFIXED), pips.alpha());
        Color disc = ColorAlpha.scaleAlpha(AFFIX_PIP_DISC, pips.alpha());
        float radius = pips.size();
        for (int i = 0; i < pips.affixes().size(); i++) {
            float cx = pips.x() + i * pips.step();
            g2.setColor(disc);
            g2.fill(new Ellipse2D.Float(cx - radius, pips.y() - radius, radius * 2, radius * 2));
            AffixPip pip = pips.affixes().get(i);
            Term affix = pip.affix();
            if (pip.notches() > 0) {
                paintNotches(g2, cx, pips.y(), radius, pip.notches(), ink);
            }
            Graphics2D symbol = (Graphics2D) g2.create();
            try {
                float side = radius * AFFIX_PIP_SYMBOL_SHARE * 2;
                symbol.translate(cx - side / 2, pips.y() - side / 2);
                symbol.scale(side / Pictogram.UNIT, side / Pictogram.UNIT);
                PictogramCatalogue.of(affix.key()).ifPresent(art -> TermIconPainter.paintLayers(symbol, art, ink, disc));
            } finally {
                symbol.dispose();
            }
        }
    }

    /** {@code notches} short ticks out of the disc's lower rim, side by side, so a pip reads its tier at a glance. */
    private static void paintNotches(Graphics2D g2, float cx, float cy, float radius, int notches, Color ink) {
        Stroke before = g2.getStroke();
        g2.setStroke(new BasicStroke(radius * AFFIX_NOTCH_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ink);
        for (int n = 0; n < notches; n++) {
            double angle = Math.PI / 2 + (n - (notches - 1) / 2.0) * AFFIX_NOTCH_SPREAD_RADIANS;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            g2.draw(new Line2D.Float(cx + cos * radius * AFFIX_NOTCH_INNER, cy + sin * radius * AFFIX_NOTCH_INNER,
                    cx + cos * radius * AFFIX_NOTCH_OUTER, cy + sin * radius * AFFIX_NOTCH_OUTER));
        }
        g2.setStroke(before);
    }

    /** One segment of the ring per stack, lit as each lands, from the top round clockwise. */
    void paintTollMark(Graphics2D g2, TollMarkDraw toll) {
        Stroke defaultStroke = g2.getStroke();
        Color lit = MarkerLooks.color(MarkerLook.TOLL);
        g2.setStroke(new BasicStroke(toll.full() ? TOLL_FULL_STROKE : TOLL_STROKE, BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_ROUND));
        float r = toll.radius();
        int segments = 360 / TOLL_SEGMENT_STEP;
        for (int i = 0; i < segments; i++) {
            float alpha = i < toll.filled() ? toll.alpha() : toll.alpha() * TOLL_UNLIT_SHARE;
            g2.setColor(ColorAlpha.scaleAlpha(lit, alpha));
            int start = 90 - i * TOLL_SEGMENT_STEP - (TOLL_SEGMENT_STEP - TOLL_SEGMENT_DEGREES) / 2;
            g2.draw(new Arc2D.Float(toll.x() - r, toll.y() - r, r * 2, r * 2, start, -TOLL_SEGMENT_DEGREES, Arc2D.OPEN));
        }
        g2.setStroke(defaultStroke);
    }

    /** A speech mark in Silence's colour, outlined dark and struck through. */
    void paintSilenceMark(Graphics2D g2, SilenceMarkDraw silence) {
        float s = silence.size();
        float x = silence.x();
        float y = silence.y();
        Area bubble = new Area(new RoundRectangle2D.Float(x - s * 0.5f, y - s * 0.41f, s, s * 0.68f, s * 0.36f,
                s * 0.36f));
        Path2D.Float tail = new Path2D.Float();
        tail.moveTo(x - s * 0.23f, y + s * 0.23f);
        tail.lineTo(x - s * 0.05f, y + s * 0.23f);
        tail.lineTo(x - s * 0.27f, y + s * 0.5f);
        tail.closePath();
        bubble.add(new Area(tail));
        Stroke defaultStroke = g2.getStroke();
        g2.setColor(ColorAlpha.scaleAlpha(SILENCE_INK, silence.alpha()));
        g2.setStroke(new BasicStroke(s * 0.18f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(bubble);
        g2.setColor(ColorAlpha.scaleAlpha(MarkerLooks.color(MarkerLook.SILENCED), silence.alpha()));
        g2.fill(bubble);
        g2.setColor(ColorAlpha.scaleAlpha(SILENCE_INK, silence.alpha()));
        g2.setStroke(new BasicStroke(s * 0.16f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Float(x - s * 0.34f, y + s * 0.16f, x + s * 0.34f, y - s * 0.34f));
        g2.setStroke(defaultStroke);
    }

    /** One dark track behind every bar, so the stack reads as one element on any floor; each fill shrinks to the left. */
    void paintEnemyBars(Graphics2D g2, EnemyBarsDraw bars) {
        float left = bars.x() - bars.width() / 2f;
        int rows = bars.bars().size();
        g2.setColor(ColorAlpha.scaleAlpha(ENEMY_BAR_TRACK, bars.alpha()));
        g2.fill(new Rectangle2D.Float(left - ENEMY_BAR_TRACK_MARGIN, bars.y() - ENEMY_BAR_TRACK_MARGIN,
                bars.width() + ENEMY_BAR_TRACK_MARGIN * 2,
                rows * ENEMY_BAR_HEIGHT + (rows - 1) * ENEMY_BAR_GAP + ENEMY_BAR_TRACK_MARGIN * 2));
        for (int i = 0; i < rows; i++) {
            EnemyBarsDraw.Bar bar = bars.bars().get(i);
            g2.setColor(ColorAlpha.scaleAlpha(EnemyLooks.barColor(bar.look()), bars.alpha()));
            float top = bars.y() + i * (ENEMY_BAR_HEIGHT + ENEMY_BAR_GAP);
            g2.fill(new Rectangle2D.Float(left, top, bars.width() * bar.fill(), ENEMY_BAR_HEIGHT));
            paintBarMark(g2, bar, left + bars.width() + ENEMY_BAR_TRACK_MARGIN + BAR_MARK_RADIUS + BAR_MARK_GAP,
                    top + ENEMY_BAR_HEIGHT / 2f);
        }
    }

    /** A diamond past the bar's end, hollow or filled; the colour the bar has just been given. */
    private static void paintBarMark(Graphics2D g2, EnemyBarsDraw.Bar bar, float x, float y) {
        if (bar.mark() == EnemyBarsDraw.BarMark.NONE) {
            return;
        }
        Path2D diamond = new Path2D.Float();
        diamond.moveTo(x, y - BAR_MARK_RADIUS);
        diamond.lineTo(x + BAR_MARK_RADIUS, y);
        diamond.lineTo(x, y + BAR_MARK_RADIUS);
        diamond.lineTo(x - BAR_MARK_RADIUS, y);
        diamond.closePath();
        Color ink = g2.getColor();
        g2.setColor(ColorAlpha.scaleAlpha(ENEMY_BAR_TRACK, ink.getAlpha() / 255f));
        g2.fill(new Ellipse2D.Float(x - BAR_MARK_RADIUS - ENEMY_BAR_TRACK_MARGIN, y - BAR_MARK_RADIUS - ENEMY_BAR_TRACK_MARGIN,
                (BAR_MARK_RADIUS + ENEMY_BAR_TRACK_MARGIN) * 2, (BAR_MARK_RADIUS + ENEMY_BAR_TRACK_MARGIN) * 2));
        g2.setColor(ink);
        if (bar.mark() == EnemyBarsDraw.BarMark.FILLED) {
            g2.fill(diamond);
        } else {
            Stroke saved = g2.getStroke();
            g2.setStroke(new BasicStroke(BAR_MARK_STROKE));
            g2.draw(diamond);
            g2.setStroke(saved);
        }
    }

    void paintEnemyDots(Graphics2D g2, EnemyDotsDraw dots) {
        float left = dots.x() - ENEMY_DOT_SPACING * (dots.dots().size() - 1) / 2f;
        for (int i = 0; i < dots.dots().size(); i++) {
            g2.setColor(ColorAlpha.scaleAlpha(EnemyLooks.dotColor(dots.dots().get(i)), dots.alpha()));
            g2.fill(new Ellipse2D.Float(left + ENEMY_DOT_SPACING * i - ENEMY_DOT_RADIUS, dots.y() - ENEMY_DOT_RADIUS,
                    ENEMY_DOT_RADIUS * 2, ENEMY_DOT_RADIUS * 2));
        }
    }
}
