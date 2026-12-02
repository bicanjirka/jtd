package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Symbols;
import td.ui.render.BeltSign;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.EnemyDotsDraw;
import td.ui.render.MarkerLook;
import td.ui.render.SilenceMarkDraw;
import td.ui.render.TollMarkDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.util.List;

/** Paints the signs of an enemy's statuses that are symbols: its belt and the Silence mark over its head. */
final class EnemySignArt {

    private static final float ENEMY_DOT_RADIUS = 1.3f;
    private static final float ENEMY_DOT_SPACING = 4.1f;
    private static final int TOLL_SEGMENT_DEGREES = 60;
    private static final int TOLL_SEGMENT_STEP = 72;
    private static final float TOLL_STROKE = 1.3f;
    private static final float TOLL_FULL_STROKE = 1.9f;
    private static final float TOLL_UNLIT_SHARE = 0.22f;
    /** A paint with no zoom of its own, such as a preview's, is laid out as at 1x. */
    private static final double MIN_ZOOM = 1e-3;
    /** From one sign's centre to the next, in symbol heights. */
    private static final float SIGN_STEP = 1.3f;
    /** How much larger a sign is at the moment it lands, and how far and strong its glow then. */
    private static final float POP_SWELL = 0.6f;
    private static final float POP_GLOW_REACH = 1.2f;
    private static final float POP_GLOW_ALPHA = 0.5f;
    /** What a sign keeps of itself while the selected tower's own come forward. */
    private static final float DIMMED_ALPHA = 0.3f;
    /** The pile beside the row: its first bead's offset in symbol heights, then each turned on round it. */
    private static final float PILE_OFFSET = 0.9f;
    private static final double PILE_TURN = 2.1;
    private static final float PILE_SPREAD = 0.65f;

    private EnemySignArt() {
    }

    /**
     * The belt before an enemy's feet: its row of symbols, or of beads where a crowd is too small for them, then the
     * pile beside it. A sign landing swells and glows for a moment; one stepping back or ending fades.
     */
    static void paintBelt(Graphics2D g2, EnemyBeltDraw belt, int scale, SceneLight light) {
        double zoom = Math.max(MIN_ZOOM, g2.getTransform().getScaleX());
        float h = BeltDetail.symbolHeight(scale, zoom);
        float bead = BeltDetail.beadRadius(scale, zoom) * 2f;
        BeltDetail detail = BeltDetail.at(zoom, belt.uncapped());
        List<BeltSign> signs = belt.signs();
        int row = signs.size() - belt.piled();
        float step = h * SIGN_STEP;
        for (int i = 0; i < row; i++) {
            BeltSign sign = signs.get(i);
            float x = belt.x() + (i - (row - 1) / 2f) * step;
            float alpha = strength(belt, sign);
            float landing = 1f - sign.pop();
            boolean asBead = detail.asBead(sign);
            float size = (asBead ? bead : h) * (1f + POP_SWELL * landing);
            if (landing > 0f) {
                Glows.paint(g2, x, belt.y(), size * POP_GLOW_REACH, MarkerLooks.color(sign.look()),
                        POP_GLOW_ALPHA * landing * alpha);
            }
            if (asBead) {
                Symbols.bead(g2, sign.look(), x, belt.y(), size, alpha);
            } else {
                Symbols.sign(g2, sign.look(), sign.strength(), x, belt.y(), size, alpha);
            }
        }
        float pileX = belt.x() + (row - 1) / 2f * step + h * PILE_OFFSET;
        for (int i = row; i < signs.size(); i++) {
            double angle = (i - row) * PILE_TURN;
            Symbols.bead(g2, signs.get(i).look(), pileX + (float) Math.cos(angle) * bead * PILE_SPREAD,
                    belt.y() + (float) Math.sin(angle) * bead / 2f, bead, strength(belt, signs.get(i)));
        }
    }

    private static float strength(EnemyBeltDraw belt, BeltSign sign) {
        return belt.alpha() * (sign.dimmed() ? DIMMED_ALPHA : 1f) * (1f - sign.fade());
    }

    /** One segment of the ring per stack, lit as each lands, from the top round clockwise. */
    static void paintTollMark(Graphics2D g2, TollMarkDraw toll) {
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

    /** Silence's struck speech bubble, a symbol raised to its least size on screen. */
    static void paintSilenceMark(Graphics2D g2, SilenceMarkDraw silence) {
        double zoom = Math.max(MIN_ZOOM, g2.getTransform().getScaleX());
        Symbols.silenced(g2, MarkerLooks.color(MarkerLook.SILENCED), silence.x(), silence.y(),
                BeltDetail.onScreen(silence.size(), zoom) * silence.swell(), silence.alpha());
    }

    static void paintEnemyDots(Graphics2D g2, EnemyDotsDraw dots) {
        float left = dots.x() - ENEMY_DOT_SPACING * (dots.dots().size() - 1) / 2f;
        for (int i = 0; i < dots.dots().size(); i++) {
            g2.setColor(ColorAlpha.scaleAlpha(EnemyLooks.dotColor(dots.dots().get(i)), dots.alpha()));
            g2.fill(new Ellipse2D.Float(left + ENEMY_DOT_SPACING * i - ENEMY_DOT_RADIUS, dots.y() - ENEMY_DOT_RADIUS,
                    ENEMY_DOT_RADIUS * 2, ENEMY_DOT_RADIUS * 2));
        }
    }
}
