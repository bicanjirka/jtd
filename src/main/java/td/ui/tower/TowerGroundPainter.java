package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.TowerSpriteDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Paints what a tower lays on the ground and over its cell's corner: its range rings, its shadow, its upgrade arrow. */
public final class TowerGroundPainter {

    /** The upgrade arrow, as shares of a cell: its size, and its centre's inset from the cell's top-left corner. */
    private static final float UPGRADE_ARROW_SIZE = 0.085f;
    private static final float UPGRADE_ARROW_INSET = 0.15f;
    private static final float UPGRADE_ARROW_OUTLINE = 0.045f;
    private static final Color UPGRADE_ARROW_EDGE = new Color(13, 14, 16);
    private static final float[] DEAD_ZONE_DASH = {5f, 4f};
    /** The minimum-range ring's line, a share of a cell: thinner than the range ring, so it reads as a hint. */
    private static final float DEAD_ZONE_STROKE_CELLS = 0.014f;

    /** What a tower lays on the ground: its range ring when selected, and its shadow. */
    public void paintTowerGround(Graphics2D g2, TowerSpriteDraw sprite, int scale, SceneLight light) {
        if (sprite.selected()) {
            float r = sprite.rangeReal();
            g2.setColor(Color.PINK);
            g2.draw(new Ellipse2D.Float(sprite.centerX() - r, sprite.centerY() - r, r * 2, r * 2));
            paintDeadZone(g2, sprite, scale);
        }
        TowerSprites.paintShadow(g2, sprite, scale, light);
    }

    /** A dashed ring for what a selected tower cannot reach close to itself. */
    private static void paintDeadZone(Graphics2D g2, TowerSpriteDraw sprite, int scale) {
        float r = sprite.minimumRangeReal();
        if (r <= 0f) {
            return;
        }
        Stroke saved = g2.getStroke();
        g2.setStroke(new BasicStroke(scale * DEAD_ZONE_STROKE_CELLS, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                DEAD_ZONE_DASH, 0f));
        g2.draw(new Ellipse2D.Float(sprite.centerX() - r, sprite.centerY() - r, r * 2, r * 2));
        g2.setStroke(saved);
    }

    /** One green up arrow in the cell's top-left corner, the same whichever tier the upgrade is in. */
    public void paintUpgradeArrow(Graphics2D g2, TowerSpriteDraw sprite, int scale) {
        Color fill = EffectLooks.color(EffectLook.UPGRADE_READY);
        Stamps.paint(g2, new UpgradeArrowLook(scale, fill), sprite.centerX() - scale * (0.5f - UPGRADE_ARROW_INSET),
                sprite.centerY() - scale * (0.5f - UPGRADE_ARROW_INSET), scale * UPGRADE_ARROW_SIZE * 1.5,
                g -> paintUpgradeArrow(g, scale, fill));
    }

    private record UpgradeArrowLook(int scale, Color fill) {
    }

    /** The arrow round the pen's origin, {@code scale} pixels to a cell; the art sheets draw it with a scale of 1. */
    static void paintUpgradeArrow(Graphics2D g2, int scale, Color fill) {
        AffineTransform save = g2.getTransform();
        g2.scale(scale, scale);
        float a = UPGRADE_ARROW_SIZE;
        float shaft = a * 0.36f;
        Path2D arrow = new Path2D.Float();
        arrow.moveTo(0, -a);
        arrow.lineTo(a * 0.9f, 0);
        arrow.lineTo(shaft, 0);
        arrow.lineTo(shaft, a * 0.9f);
        arrow.lineTo(-shaft, a * 0.9f);
        arrow.lineTo(-shaft, 0);
        arrow.lineTo(-a * 0.9f, 0);
        arrow.closePath();
        g2.setStroke(new BasicStroke(UPGRADE_ARROW_OUTLINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(UPGRADE_ARROW_EDGE);
        g2.draw(arrow);
        g2.setColor(fill);
        g2.fill(arrow);
        g2.setTransform(save);
    }
}
