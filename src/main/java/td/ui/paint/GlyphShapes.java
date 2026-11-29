package td.ui.paint;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** The small shapes the board's marks, the enemies' bodies and the sheets' glyphs are cut from, centred on the origin. */
public final class GlyphShapes {

    private GlyphShapes() {
    }

    /** A sideways arrowhead, shared by path markers and rank stripes. */
    public static Shape chevronShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(-size, -size);
        p.lineTo(size, 0);
        p.lineTo(-size, size);
        p.lineTo(-size * 0.4f, 0);
        p.closePath();
        return p;
    }

    /** A skull built from {@link Area} operations: cranium and jaw, minus eyes and nose. */
    public static Shape skullShape(float scale) {
        Area skull = new Area(circleShape(scale));
        Shape jaw = new Rectangle2D.Float(-scale * 0.55f, scale * 0.1f, scale * 1.1f, scale * 0.55f);
        skull.add(new Area(jaw));
        float eyeRadius = scale * 0.22f;
        Shape leftEye = new Ellipse2D.Float(-scale * 0.5f, -scale * 0.15f, eyeRadius * 2, eyeRadius * 2);
        Shape rightEye = new Ellipse2D.Float(scale * 0.5f - eyeRadius * 2, -scale * 0.15f, eyeRadius * 2, eyeRadius * 2);
        skull.subtract(new Area(leftEye));
        skull.subtract(new Area(rightEye));
        GeneralPath nose = new GeneralPath();
        nose.moveTo(0, scale * 0.05f);
        nose.lineTo(-scale * 0.12f, scale * 0.32f);
        nose.lineTo(scale * 0.12f, scale * 0.32f);
        nose.closePath();
        skull.subtract(new Area(nose));
        return skull;
    }


    /** A carved rune down a slab's face. */
    public static Shape runeShape(float scale) {
        Area rune = new Area(new Rectangle2D.Float(-scale * 0.06f, -scale * 0.6f, scale * 0.12f, scale * 1.3f));
        rune.add(new Area(new Rectangle2D.Float(-scale * 0.28f, -scale * 0.3f, scale * 0.56f, scale * 0.1f)));
        rune.add(new Area(new Rectangle2D.Float(-scale * 0.2f, scale * 0.2f, scale * 0.4f, scale * 0.1f)));
        return rune;
    }

    public static Shape circleShape(float scale) {
        return new Ellipse2D.Float(-scale, -scale, scale * 2, scale * 2);
    }

    public static Shape triangleShape(float scale, boolean up) {
        int u = up ? 1 : -1;
        double point = (Math.sqrt(3) * scale) / 2;
        GeneralPath p = new GeneralPath();
        p.moveTo(0.0f, -scale * u);
        p.lineTo(-point * u, scale / 2 * u);
        p.lineTo(point * u, scale / 2 * u);
        p.closePath();
        return p;
    }


    /** A rotated square. */
    public static Shape diamondShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(0, -size);
        p.lineTo(size, 0);
        p.lineTo(0, size);
        p.lineTo(-size, 0);
        p.closePath();
        return p;
    }

    /** One angular shard, a part of {@link #crystalShape}. */
    public static Shape shardShape(float size, double rotationRadians) {
        GeneralPath p = new GeneralPath();
        p.moveTo(0, -size);
        p.lineTo(size * 0.35f, -size * 0.2f);
        p.lineTo(size * 0.15f, size);
        p.lineTo(-size * 0.15f, size);
        p.lineTo(-size * 0.35f, -size * 0.2f);
        p.closePath();
        return AffineTransform.getRotateInstance(rotationRadians).createTransformedShape(p);
    }

    /** Three overlapping shards, faceted so ice reads unlike any smooth body. */
    public static Shape crystalShape(float size) {
        Area crystal = new Area(shardShape(size, 0));
        crystal.add(new Area(shardShape(size * 0.75f, 2.1)));
        crystal.add(new Area(shardShape(size * 0.6f, -2.4)));
        return crystal;
    }

    /** A ring with {@code innerFraction} of {@code size} cut out. */
    public static Shape ringShape(float size, float innerFraction) {
        Area ring = new Area(circleShape(size));
        ring.subtract(new Area(circleShape(size * innerFraction)));
        return ring;
    }

    public static Shape starShape(int points, float outerRadius, float innerRadius) {
        GeneralPath p = new GeneralPath();
        for (int i = 0; i < points * 2; i++) {
            double angle = Math.PI * i / points - Math.PI / 2;
            float r = (i % 2 == 0) ? outerRadius : innerRadius;
            float x = (float) (Math.cos(angle) * r);
            float y = (float) (Math.sin(angle) * r);
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.closePath();
        return p;
    }

    /** A heater shield: flat top, sides curving to a point. */
    public static Shape shieldShape(float size) {
        Path2D.Float shield = new Path2D.Float();
        shield.moveTo(-size, -size);
        shield.lineTo(size, -size);
        shield.lineTo(size, -size * 0.1f);
        shield.quadTo(size * 0.9f, size * 0.7f, 0f, size * 1.1f);
        shield.quadTo(-size * 0.9f, size * 0.7f, -size, -size * 0.1f);
        shield.closePath();
        return shield;
    }

    /** A tick mark, to be stroked. */
    public static Shape checkShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(-size, 0);
        p.lineTo(-size * 0.3f, size * 0.7f);
        p.lineTo(size, -size * 0.7f);
        return p;
    }

    /** A padlock's body: the lower part of the glyph box. */
    public static Shape lockBodyShape(float size) {
        return new RoundRectangle2D.Float(-size * 0.8f, -size * 0.1f, size * 1.6f, size * 1.1f, size * 0.3f, size * 0.3f);
    }

    /** A padlock's shackle: an arch standing on the body. */
    public static Shape lockShackleShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(-size * 0.5f, -size * 0.1f);
        p.lineTo(-size * 0.5f, -size * 0.45f);
        p.quadTo(-size * 0.5f, -size, 0, -size);
        p.quadTo(size * 0.5f, -size, size * 0.5f, -size * 0.45f);
        p.lineTo(size * 0.5f, -size * 0.1f);
        return p;
    }

    public static Shape crossStrokesShape(float size) {
        GeneralPath p = new GeneralPath();
        p.moveTo(-size, -size);
        p.lineTo(size, size);
        p.moveTo(size, -size);
        p.lineTo(-size, size);
        return p;
    }
}
