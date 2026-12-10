package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.SceneLight;
import td.ui.render.TowerCutDraw;
import td.ui.render.TowerSeamDraw;
import td.ui.render.TowerSpriteDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** Paints a tower cut in two and gone dark, the cut across it closing, and the line the cut took over the board. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TowerCutArt {

    private static final Color LIGHT = new Color(0xF03A5C);
    private static final Color STEEL = new Color(0xFFEFF4);
    private static final Color DARK = new Color(0x050307);
    /** How far apart the halves stand, how far the cut runs, and how far round the tower it is dark, in cells. */
    private static final double APART = 0.3;
    private static final double CUT = 0.95;
    private static final double SHADE = 0.75;
    private static final double LIFT = 0.18;
    private static final double SLANT = 0.6;

    private TowerCutArt() {
    }

    static void paint(Graphics2D g2, TowerCutDraw cut, int scale, SceneLight light) {
        TowerSpriteDraw tower = cut.sprite();
        double x = tower.centerX();
        double y = tower.centerY() - LIFT * scale;
        double angle = (tower.boardX() + tower.boardY()) % 2 == 0 ? -SLANT : SLANT;
        double slid = Easing.out(cut.left() * 3) * APART * scale / 2;
        dark(g2, x, y, scale, 0.95);
        half(g2, tower, scale, light, new double[] {x, y, angle, slid}, 1);
        half(g2, tower, scale, light, new double[] {x, y, angle, slid}, -1);
        dark(g2, x, y, scale, 0.4);
        double dx = Math.cos(angle) * scale * CUT * (0.35 + 0.65 * cut.left());
        double dy = Math.sin(angle) * scale * CUT * (0.35 + 0.65 * cut.left());
        Glows.paint(g2, x, y, scale * 0.8, LIGHT, 0.45);
        g2.setColor(ColorAlpha.withAlpha(LIGHT, 190));
        g2.fill(sliver(x - dx, y - dy, x + dx, y + dy, scale * 0.16));
        g2.setColor(STEEL);
        g2.fill(sliver(x - dx, y - dy, x + dx, y + dy, scale * 0.07));
    }

    private static void dark(Graphics2D g2, double x, double y, int scale, double alpha) {
        Glows.paint(g2, x, y, scale * SHADE, DARK, alpha);
        Glows.paint(g2, x, y, scale * SHADE, DARK, alpha);
    }

    /** The half of {@code tower} on one side of the cut: through x, y at an angle, slid so far along it. */
    private static void half(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light, double[] cut, int side) {
        Shape clip = g2.getClip();
        AffineTransform board = g2.getTransform();
        g2.translate(Math.cos(cut[2]) * cut[3] * side, Math.sin(cut[2]) * cut[3] * side);
        g2.rotate(cut[2], cut[0], cut[1]);
        double far = scale * 2.0;
        g2.clip(new Rectangle2D.Double(cut[0] - far, side > 0 ? cut[1] : cut[1] - far, far * 2, far));
        g2.rotate(-cut[2], cut[0], cut[1]);
        TowerSprites.paint(g2, tower, scale, light);
        g2.setTransform(board);
        g2.setClip(clip);
    }

    static void paintSeam(Graphics2D g2, TowerSeamDraw seam, int scale) {
        double far = Math.max(1, Math.hypot(seam.x() - seam.fromX(), seam.y() - seam.fromY()));
        double dx = (seam.x() - seam.fromX()) / far;
        double dy = (seam.y() - seam.fromY()) / far;
        if (seam.struck() <= 0f) {
            // A thread of light feels its way to the tower.
            g2.setColor(ColorAlpha.withAlpha(LIGHT, (int) (90 + 120 * seam.threat())));
            g2.fill(along(seam, dx, dy, far * Easing.inOut(seam.threat()), scale * 0.07));
            Glows.paint(g2, seam.x(), seam.y(), scale * 0.9, LIGHT, 0.6 * Easing.inOut(0.6, 1, seam.threat()));
            return;
        }
        double out = (far + seam.reach()) * Easing.out(seam.struck() * 4);
        double hot = 1 - Easing.inOut(0.1, 1, seam.struck());
        g2.setColor(ColorAlpha.withAlpha(LIGHT, (int) (255 * Math.max(0.5 * hot, 0.22 * seam.left()))));
        g2.fill(along(seam, dx, dy, out, scale * (0.05 + 0.75 * hot)));
        if (hot > 0) {
            g2.setColor(ColorAlpha.withAlpha(STEEL, (int) (255 * Math.min(1, hot * 1.5))));
            g2.fill(along(seam, dx, dy, out, scale * 0.3 * hot));
        }
    }

    /** {@code out} of the way along the seam, {@code wide} in its middle. */
    private static Path2D.Double along(TowerSeamDraw seam, double dx, double dy, double out, double wide) {
        return sliver(seam.fromX(), seam.fromY(), seam.fromX() + dx * out, seam.fromY() + dy * out, wide);
    }

    private static Path2D.Double sliver(double x0, double y0, double x1, double y1, double wide) {
        double length = Math.max(1e-6, Math.hypot(x1 - x0, y1 - y0));
        double nx = -(y1 - y0) / length * wide / 2;
        double ny = (x1 - x0) / length * wide / 2;
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x0, y0);
        path.lineTo((x0 + x1) / 2 + nx, (y0 + y1) / 2 + ny);
        path.lineTo(x1, y1);
        path.lineTo((x0 + x1) / 2 - nx, (y0 + y1) / 2 - ny);
        path.closePath();
        return path;
    }
}
