package td.ui.board;

import td.path.Vec2;
import td.ui.paint.Hud;
import td.ui.render.AimDraw;
import td.ui.render.AimGroundDraw;
import td.ui.render.AimSignDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints the spell in the player's hand plainly: hairline rings, bands, stretches and cells with a faint fill, in the text colour,
 * or in the problem colour where a cast would not land.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimPainter {

    private static final int FILL_ALPHA = 36;
    private static final int LINE_ALPHA = 210;
    private static final float HAIRLINE = 1.5f;
    private static final float UNIT_LINE = 2f;
    private static final float[] DASH = {4f, 3f};
    private static final Font LABEL_FONT = Hud.font(Font.BOLD, Hud.CAPTION);
    private static final Color LABEL_BACK = new Color(0, 0, 0, 150);
    private static final int LABEL_PAD = 3;

    private AimPainter() {
    }

    static void paint(Graphics2D g2, AimDraw aim) {
        Color ink = aim.valid() ? Hud.FOREGROUND : Hud.SHORT;
        Color line = withAlpha(ink, LINE_ALPHA);
        Color fill = withAlpha(ink, FILL_ALPHA);
        switch (aim) {
            case AimGroundDraw ground -> paintGround(g2, ground, line, fill);
            case AimSignDraw sign -> paintSign(g2, sign, line);
        }
    }

    private static void paintGround(Graphics2D g2, AimGroundDraw ground, Color line, Color fill) {
        g2.setStroke(new BasicStroke(HAIRLINE));
        for (AimDraw.Circle ring : ground.rings()) {
            fillAndDraw(g2, circle(ring), line, fill);
        }
        for (AimDraw.Band lane : ground.lanes()) {
            fillAndDraw(g2, band(lane), line, fill);
        }
        for (AimDraw.Trail trail : ground.trails()) {
            paintTrail(g2, trail, line, fill);
        }
        for (AimDraw.Square cell : ground.cells()) {
            fillAndDraw(g2, new Rectangle2D.Float(cell.x(), cell.y(), cell.side(), cell.side()), line, fill);
        }
    }

    /** A stretch of a lane: a faint band its width across, a hairline down its middle. */
    private static void paintTrail(Graphics2D g2, AimDraw.Trail trail, Color line, Color fill) {
        if (trail.points().size() < 2) {
            return;
        }
        Path2D.Float along = new Path2D.Float();
        along.moveTo(trail.points().getFirst().x(), trail.points().getFirst().y());
        for (Vec2 point : trail.points().subList(1, trail.points().size())) {
            along.lineTo(point.x(), point.y());
        }
        Stroke kept = g2.getStroke();
        g2.setColor(fill);
        g2.setStroke(new BasicStroke(trail.width(), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.draw(along);
        g2.setColor(line);
        g2.setStroke(kept);
        g2.draw(along);
    }

    private static void paintSign(Graphics2D g2, AimSignDraw sign, Color line) {
        g2.setColor(line);
        g2.setStroke(new BasicStroke(UNIT_LINE));
        for (AimDraw.Circle unit : sign.units()) {
            g2.draw(circle(unit));
        }
        sign.caster().ifPresent(caster -> {
            g2.setStroke(new BasicStroke(HAIRLINE, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, DASH, 0f));
            g2.draw(circle(caster));
        });
        sign.label().ifPresent(label -> paintLabel(g2, label, line));
    }

    private static void paintLabel(Graphics2D g2, AimDraw.Label label, Color ink) {
        g2.setFont(LABEL_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        float width = metrics.stringWidth(label.text());
        float left = label.x() - width / 2;
        float baseline = label.y();
        g2.setColor(LABEL_BACK);
        g2.fill(new Rectangle2D.Float(left - LABEL_PAD, baseline - metrics.getAscent() - LABEL_PAD / 2f,
                width + 2 * LABEL_PAD, metrics.getAscent() + metrics.getDescent() + LABEL_PAD));
        g2.setColor(ink);
        g2.drawString(label.text(), left, baseline);
    }

    private static void fillAndDraw(Graphics2D g2, Shape shape, Color line, Color fill) {
        g2.setColor(fill);
        g2.fill(shape);
        g2.setColor(line);
        g2.draw(shape);
    }

    private static Shape circle(AimDraw.Circle circle) {
        return new Ellipse2D.Float(circle.x() - circle.radius(), circle.y() - circle.radius(), 2 * circle.radius(),
                2 * circle.radius());
    }

    /** The band as a rectangle turned along its line. */
    private static Shape band(AimDraw.Band band) {
        double dx = band.toX() - band.fromX();
        double dy = band.toY() - band.fromY();
        double length = Math.hypot(dx, dy);
        Rectangle2D.Double straight = new Rectangle2D.Double(0, -band.width() / 2.0, length, band.width());
        AffineTransform along = AffineTransform.getTranslateInstance(band.fromX(), band.fromY());
        along.rotate(Math.atan2(dy, dx));
        return along.createTransformedShape(straight);
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }
}
