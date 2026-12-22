package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Hud;
import td.ui.paint.Symbols;
import td.ui.render.AimDraw;
import td.ui.render.AimSignDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * The signs of the spell in hand, over everything the player reads, flat and facing the viewer with a crisp dark edge:
 * four corners framing each unit it would take, the middle of each landing, the name of the first unit, and the mark of
 * the tower that would cast it. Where it would cast nothing, a cross on each place it was aimed and on each unit.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimSignArt {

    /** A frame's corner along each side, as a share of its half width, its stroke in cells, and its least in pixels. */
    private static final float CORNER = 0.42f;
    private static final float STROKE = 0.05f;
    private static final float STROKE_LEAST = 1.6f;
    /** The dark edge round a sign's strokes, as wide again as a share of its stroke. */
    private static final float EDGE = 1.2f;
    /** A cross's arms: where each starts out from its middle, as a share of its reach, and how far past a unit it runs. */
    private static final float CROSS_IN = 0.18f;
    private static final float CROSS_PAST = 1.4f;
    /** In cells: a landing's dot, a Nuke's, and a called Flare's star, its arm and its waist. */
    private static final float LANDING_DOT = 0.085f;
    private static final float NUKE_DOT = 0.13f;
    private static final float FLARE_ARM = 0.2f;
    private static final float FLARE_WAIST = 0.05f;
    /** The casting tower's echo ring: how far out of its ring, in cells, how wide against a sign's stroke, how strong. */
    private static final float CASTER_STROKE = 0.03f;
    private static final float ECHO_OUT = 0.13f;
    private static final float ECHO_WIDTH = 0.7f;
    private static final float ECHO_ALPHA = 0.55f;
    private static final Font LABEL_FONT = Hud.font(Font.BOLD, Hud.CAPTION);
    private static final Color LABEL_BACK = ColorAlpha.withAlpha(Symbols.EDGE, 200);
    private static final int LABEL_PAD = 3;
    private static final float LABEL_ROUND = 6f;

    private AimSignArt() {
    }

    static void paint(Graphics2D g2, AimSignDraw sign, int scale) {
        Color ink = AimPainter.inkOf(sign.valid());
        for (AimDraw.Ring landing : sign.landings()) {
            edged(g2, heart(landing, scale), ink, scale);
        }
        for (AimDraw.Circle unit : sign.units()) {
            if (sign.valid()) {
                frame(g2, unit, ink, scale);
            } else {
                cross(g2, unit.x(), unit.y(), unit.radius() * CROSS_PAST, ink, scale);
            }
        }
        for (AimDraw.Circle aimed : sign.crosses()) {
            cross(g2, aimed.x(), aimed.y(), aimed.radius(), ink, scale);
        }
        sign.caster().ifPresent(caster -> caster(g2, caster, scale));
        sign.label().ifPresent(label -> label(g2, label, ink));
    }

    /** A landing's middle: a dot for a shell, a larger one for a Nuke inside its double ring, a star for a called Flare. */
    private static Shape heart(AimDraw.Ring landing, int scale) {
        return switch (landing.role()) {
            case NUKE -> AimPainter.circle(landing.x(), landing.y(), scale * NUKE_DOT);
            case CALLED -> flare(landing.x(), landing.y(), scale);
            case LANDING, REACH, SNAP -> AimPainter.circle(landing.x(), landing.y(), scale * LANDING_DOT);
        };
    }

    /** A four-pointed star, a flare's burst, round {@code x}, {@code y}. */
    private static Shape flare(float x, float y, int scale) {
        float arm = scale * FLARE_ARM;
        float waist = scale * FLARE_WAIST;
        Path2D.Float star = new Path2D.Float();
        star.moveTo(x, y - arm);
        star.lineTo(x + waist, y - waist);
        star.lineTo(x + arm, y);
        star.lineTo(x + waist, y + waist);
        star.lineTo(x, y + arm);
        star.lineTo(x - waist, y + waist);
        star.lineTo(x - arm, y);
        star.lineTo(x - waist, y - waist);
        star.closePath();
        return star;
    }

    /** Four corners round {@code unit}, its body inside them left clear. */
    private static void frame(Graphics2D g2, AimDraw.Circle unit, Color ink, int scale) {
        float r = unit.radius();
        float arm = r * CORNER;
        Path2D.Float corners = new Path2D.Float();
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                float x = unit.x() + sx * r;
                float y = unit.y() + sy * r;
                corners.moveTo(x - sx * arm, y);
                corners.lineTo(x, y);
                corners.lineTo(x, y - sy * arm);
            }
        }
        stroke(g2, corners, ink, scale);
    }

    /**
     * "This casts nothing": an X round {@code x}, {@code y}, its arms {@code out} long from a middle left open just
     * enough that what it was aimed at shows through; never four short arms pointing in, which a sight has.
     */
    private static void cross(Graphics2D g2, float x, float y, float out, Color ink, int scale) {
        float in = out * CROSS_IN;
        Path2D.Float arms = new Path2D.Float();
        for (int quarter = 0; quarter < 4; quarter++) {
            double angle = Math.PI / 4 + quarter * Math.PI / 2;
            float dx = (float) Math.cos(angle);
            float dy = (float) Math.sin(angle);
            arms.moveTo(x + dx * in, y + dy * in);
            arms.lineTo(x + dx * out, y + dy * out);
        }
        stroke(g2, arms, ink, scale);
    }

    /**
     * The tower that would cast: a ring round its footing with a fainter one outside it, as what it sends goes out; told
     * from a selected tower's lit footing and from the corners round a unit. Always in the hand's ink, never red: the
     * tower is not what is wrong, and red rings round it would make a target of it.
     */
    private static void caster(Graphics2D g2, AimDraw.Circle caster, int scale) {
        Color ink = AimPainter.INK;
        float width = (float) Math.max(STROKE_LEAST / AimPainter.device(g2), scale * CASTER_STROKE);
        Shape ring = AimPainter.circle(caster.x(), caster.y(), caster.radius());
        g2.setStroke(new BasicStroke(width * (1 + EDGE)));
        g2.setColor(Symbols.EDGE);
        g2.draw(ring);
        g2.setStroke(new BasicStroke(width));
        g2.setColor(ink);
        g2.draw(ring);
        g2.setStroke(new BasicStroke(width * ECHO_WIDTH));
        g2.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * ECHO_ALPHA)));
        g2.draw(AimPainter.circle(caster.x(), caster.y(), caster.radius() + scale * ECHO_OUT));
    }

    /** {@code shape} filled with {@code ink} inside a crisp dark edge, so it reads over fire and bodies alike. */
    private static void edged(Graphics2D g2, Shape shape, Color ink, int scale) {
        float width = (float) Math.max(STROKE_LEAST / AimPainter.device(g2), scale * STROKE) * EDGE;
        g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Symbols.EDGE);
        g2.draw(shape);
        g2.setColor(ink);
        g2.fill(shape);
    }

    /** {@code shape} in {@code ink} over a crisp dark edge, as a sign on the board is. */
    private static void stroke(Graphics2D g2, Shape shape, Color ink, int scale) {
        float width = (float) Math.max(STROKE_LEAST / AimPainter.device(g2), scale * STROKE);
        g2.setStroke(new BasicStroke(width * (1 + EDGE), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Symbols.EDGE);
        g2.draw(shape);
        g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ink);
        g2.draw(shape);
    }

    private static void label(Graphics2D g2, AimDraw.Label label, Color ink) {
        g2.setFont(LABEL_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        float width = metrics.stringWidth(label.text());
        float left = label.x() - width / 2;
        float baseline = label.y();
        g2.setColor(LABEL_BACK);
        g2.fill(new RoundRectangle2D.Float(left - LABEL_PAD, baseline - metrics.getAscent() - LABEL_PAD / 2f,
                width + 2 * LABEL_PAD, metrics.getAscent() + metrics.getDescent() + LABEL_PAD, LABEL_ROUND,
                LABEL_ROUND));
        g2.setColor(ink);
        g2.drawString(label.text(), left, baseline);
    }
}
