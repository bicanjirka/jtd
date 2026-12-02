package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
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
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Paints the signs of an enemy's statuses that are symbols: its dots, the Toll ring and the Silence mark. */
final class EnemySignArt {

    private static final float ENEMY_DOT_RADIUS = 1.3f;
    private static final float ENEMY_DOT_SPACING = 4.1f;
    private static final int TOLL_SEGMENT_DEGREES = 60;
    private static final int TOLL_SEGMENT_STEP = 72;
    private static final float TOLL_STROKE = 1.3f;
    private static final float TOLL_FULL_STROKE = 1.9f;
    private static final float TOLL_UNLIT_SHARE = 0.22f;
    private static final Color SILENCE_INK = new Color(0x0d0e10);

    private EnemySignArt() {
    }

    /** The belt of signs under an enemy; none is drawn yet. */
    static void paintBelt(Graphics2D g2, EnemyBeltDraw belt, int scale, SceneLight light) {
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

    /** A speech mark in Silence's colour, outlined dark and struck through. */
    static void paintSilenceMark(Graphics2D g2, SilenceMarkDraw silence) {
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

    static void paintEnemyDots(Graphics2D g2, EnemyDotsDraw dots) {
        float left = dots.x() - ENEMY_DOT_SPACING * (dots.dots().size() - 1) / 2f;
        for (int i = 0; i < dots.dots().size(); i++) {
            g2.setColor(ColorAlpha.scaleAlpha(EnemyLooks.dotColor(dots.dots().get(i)), dots.alpha()));
            g2.fill(new Ellipse2D.Float(left + ENEMY_DOT_SPACING * i - ENEMY_DOT_RADIUS, dots.y() - ENEMY_DOT_RADIUS,
                    ENEMY_DOT_RADIUS * 2, ENEMY_DOT_RADIUS * 2));
        }
    }
}
