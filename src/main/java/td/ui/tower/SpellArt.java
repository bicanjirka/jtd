package td.ui.tower;

import td.ui.paint.MarkerLooks;
import td.ui.render.HexGlyph;
import td.ui.render.MarkerLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.EnumMap;
import java.util.Map;

/**
 * What the spellcasting Bursts' art shares: the forks' colours, the hexes' glyphs and colours, a glowing stroke and a
 * jagged line.
 */
final class SpellArt {

    static final Color STORM_GLOW = new Color(0x5a96ff);
    static final Color STORM_BODY = new Color(0xaad7ff);
    static final Color ARCANE_GLOW = new Color(0xa85aff);
    static final Color SHOCK_BLACK = new Color(0x0c0c14);

    /** The share of a moment its first flash lasts. */
    static final double FLASH_SHARE = 0.25;

    /** Each glyph at a size of one, built once. */
    private static final Map<HexGlyph, Shape> GLYPHS = glyphs();

    private SpellArt() {
    }

    // ---- glyphs ----------------------------------------------------------------------------------------------------

    private static Map<HexGlyph, Shape> glyphs() {
        Map<HexGlyph, Shape> glyphs = new EnumMap<>(HexGlyph.class);
        for (HexGlyph glyph : HexGlyph.values()) {
            glyphs.put(glyph, switch (glyph) {
                case DOOM -> skull();
                case BLIGHT -> drop();
                case BACKLASH -> brokenHeart();
                case EFFIGY -> doll();
            });
        }
        return glyphs;
    }

    private static Shape skull() {
        Area skull = new Area(new Ellipse2D.Double(-0.78, -0.95, 1.56, 1.4));
        skull.add(new Area(new Rectangle2D.Double(-0.46, 0.2, 0.92, 0.62)));
        skull.subtract(new Area(new Ellipse2D.Double(-0.56, -0.38, 0.42, 0.44)));
        skull.subtract(new Area(new Ellipse2D.Double(0.14, -0.38, 0.42, 0.44)));
        Path2D.Double nose = new Path2D.Double();
        nose.moveTo(0, 0.08);
        nose.lineTo(0.13, 0.32);
        nose.lineTo(-0.13, 0.32);
        nose.closePath();
        skull.subtract(new Area(nose));
        for (int i = -1; i <= 1; i += 2) {
            skull.subtract(new Area(new Rectangle2D.Double(i * 0.16 - 0.04, 0.56, 0.08, 0.3)));
        }
        return skull;
    }

    private static Shape drop() {
        Path2D.Double drop = new Path2D.Double();
        drop.moveTo(0, -1);
        drop.curveTo(0.2, -0.55, 0.68, -0.15, 0.68, 0.3);
        drop.curveTo(0.68, 0.72, 0.36, 0.98, 0, 0.98);
        drop.curveTo(-0.36, 0.98, -0.68, 0.72, -0.68, 0.3);
        drop.curveTo(-0.68, -0.15, -0.2, -0.55, 0, -1);
        drop.closePath();
        Area area = new Area(drop);
        area.subtract(new Area(new Ellipse2D.Double(-0.42, 0.12, 0.28, 0.36)));
        area.add(new Area(new Ellipse2D.Double(0.62, -0.62, 0.3, 0.3)));
        area.add(new Area(new Ellipse2D.Double(0.82, -0.98, 0.18, 0.18)));
        return area;
    }

    private static Shape brokenHeart() {
        Path2D.Double heart = new Path2D.Double();
        heart.moveTo(0, -0.42);
        heart.curveTo(0.3, -1.02, 1.08, -0.86, 0.98, -0.22);
        heart.curveTo(0.9, 0.28, 0.32, 0.62, 0, 0.98);
        heart.curveTo(-0.32, 0.62, -0.9, 0.28, -0.98, -0.22);
        heart.curveTo(-1.08, -0.86, -0.3, -1.02, 0, -0.42);
        heart.closePath();
        Path2D.Double crack = new Path2D.Double();
        crack.moveTo(0, -0.5);
        crack.lineTo(-0.2, -0.12);
        crack.lineTo(0.16, 0.18);
        crack.lineTo(-0.1, 0.5);
        crack.lineTo(0.04, 1.1);
        Area area = new Area(heart);
        area.subtract(new Area(new BasicStroke(0.16f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER)
                .createStrokedShape(crack)));
        return area;
    }

    private static Shape doll() {
        Area doll = new Area(new Ellipse2D.Double(-0.34, -1, 0.68, 0.68));
        Path2D.Double body = new Path2D.Double();
        body.moveTo(-0.92, -0.3);
        body.lineTo(0.92, -0.3);
        body.lineTo(0.92, 0.0);
        body.lineTo(0.36, 0.0);
        body.lineTo(0.36, 0.34);
        body.lineTo(0.52, 1);
        body.lineTo(0.16, 1);
        body.lineTo(0, 0.56);
        body.lineTo(-0.16, 1);
        body.lineTo(-0.52, 1);
        body.lineTo(-0.36, 0.34);
        body.lineTo(-0.36, 0.0);
        body.lineTo(-0.92, 0.0);
        body.closePath();
        doll.add(new Area(body));
        Path2D.Double stitch = new Path2D.Double();
        stitch.moveTo(-0.18, 0.06);
        stitch.lineTo(0.18, 0.3);
        stitch.moveTo(0.18, 0.06);
        stitch.lineTo(-0.18, 0.3);
        doll.subtract(new Area(new BasicStroke(0.09f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER)
                .createStrokedShape(stitch)));
        return doll;
    }

    /** {@code glyph} centred on {@code x, y}, {@code size} pixels from its centre to its edge. */
    static Shape glyph(HexGlyph glyph, double x, double y, double size) {
        AffineTransform place = AffineTransform.getTranslateInstance(x, y);
        place.scale(size, size);
        return place.createTransformedShape(GLYPHS.get(glyph));
    }

    /** The colour of the hex {@code glyph} stands for, its status mark's. */
    static Color hexColor(HexGlyph glyph) {
        return MarkerLooks.color(switch (glyph) {
            case DOOM -> MarkerLook.DOOM;
            case BLIGHT -> MarkerLook.BLIGHT;
            case BACKLASH -> MarkerLook.BACKLASH;
            case EFFIGY -> MarkerLook.EFFIGY;
        });
    }

    static void stroke(Graphics2D g2, Shape shape, double width, Color color, double alpha) {
        if (alpha <= 0) {
            return;
        }
        g2.setStroke(new BasicStroke((float) Math.max(0.8, width), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(color, alpha));
        g2.draw(shape);
    }

    /** A jagged line of {@code joints} pieces from one point to another, each joint swinging up to {@code swing}. */
    static Path2D.Double zigzag(double fromX, double fromY, double toX, double toY, int joints, double swing,
                                        int seed) {
        double dx = toX - fromX;
        double dy = toY - fromY;
        double length = Math.hypot(dx, dy);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(fromX, fromY);
        if (length > 0) {
            double nx = -dy / length;
            double ny = dx / length;
            for (int i = 1; i < joints; i++) {
                double t = (double) i / joints;
                double off = (ParticleArt.hash(seed, i) - 0.5) * 2 * swing;
                path.lineTo(fromX + dx * t + nx * off, fromY + dy * t + ny * off);
            }
        }
        path.lineTo(toX, toY);
        return path;
    }
}
