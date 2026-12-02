package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.GroundMarks;
import td.ui.paint.SceneLight;
import td.ui.paint.Symbols;
import td.ui.paint.TowerLooks;
import td.ui.render.EffectLook;
import td.ui.render.RefundMarkDraw;
import td.ui.render.TowerGroundDraw;
import td.ui.render.TowerShadowDraw;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints what a tower lays on the ground and the symbols over it: a selected tower's lit footing, its reach a hairline in
 * its own colour and its dead zone a darker field, its shadow, the upgrade arrow over it and the refund coin at its foot.
 */
public final class TowerGroundPainter {

    /** The upgrade arrow's height as a share of a cell, the least it may be, and how high over the ground it floats. */
    private static final float UPGRADE_ARROW_HEIGHT = 0.24f;
    private static final float UPGRADE_ARROW_LEAST = 5.5f;
    private static final float UPGRADE_ARROW_LIFT = 0.85f;
    /** It bobs this share of its height, at this pace in radians a second. */
    private static final float UPGRADE_ARROW_BOB = 0.06f;
    private static final float UPGRADE_ARROW_PACE = 3f;
    /** The lit footing of a selected tower: as far as a share of a cell, how strong, how pale. */
    private static final float FOOTING_LIGHT_REACH = 0.75f;
    private static final float FOOTING_LIGHT_ALPHA = 0.3f;
    private static final float FOOTING_LIGHT_PALE = 0.5f;
    private static final float REACH_PALE = 0.25f;
    private static final float REACH_ALPHA = 0.95f;
    private static final Color DEAD_ZONE_FLOOR = new Color(0x0a0c10);
    private static final float DEAD_ZONE_ALPHA = 0.22f;
    private static final float DEAD_ZONE_EDGE_DARK = 0.2f;
    private static final float DEAD_ZONE_EDGE_ALPHA = 0.35f;

    /** What a tower lays on the ground: when selected its lit footing, its reach and its dead zone; its moving shadow. */
    public void paintTowerGround(Graphics2D g2, TowerGroundDraw ground, int scale, SceneLight light) {
        TowerSpriteDraw sprite = ground.sprite();
        if (sprite.selected()) {
            Color identity = TowerLooks.color(sprite.look());
            Glows.paint(g2, sprite.centerX(), sprite.centerY(), scale * FOOTING_LIGHT_REACH,
                    BeingPainter.mix(identity, Color.WHITE, FOOTING_LIGHT_PALE), FOOTING_LIGHT_ALPHA);
            paintDeadZone(g2, sprite, scale, identity);
            GroundMarks.reach(g2, sprite.centerX(), sprite.centerY(), sprite.rangeReal() / scale, scale,
                    BeingPainter.mix(identity, Color.WHITE, REACH_PALE), REACH_ALPHA);
        }
        if (ground.castsShadow()) {
            TowerSprites.paintShadow(g2, sprite, scale, light);
        }
    }

    /** What a settled tower's shadow holds, in board pixels. */
    public static Rectangle2D settledShadowBounds(TowerShadowDraw shadow, int scale) {
        Rectangle2D box = TowerWorks.designOf(shadow.look()).isPresent()
                ? WorkSprites.shadowBounds(shadow.tier(), shadow.sanctuary(), scale)
                : TowerSprites.foundationShadowBounds(shadow.tier(), scale);
        box.setRect(box.getX() + shadow.centerX(), box.getY() + shadow.centerY(), box.getWidth(), box.getHeight());
        return box;
    }

    /** A settled tower's shadow, laid once into the ground's kept picture. */
    public static void paintSettledShadow(Graphics2D g2, TowerShadowDraw shadow, int scale, SceneLight light) {
        if (TowerWorks.designOf(shadow.look()).isPresent()) {
            WorkSprites.paintShadow(g2, shadow.centerX(), shadow.centerY(), shadow.tier(), 1f, shadow.sanctuary(), scale,
                    light);
        } else {
            TowerSprites.paintFoundationShadow(g2, shadow.centerX(), shadow.centerY(), shadow.tier(), 1f, scale, light);
        }
    }

    /** What a selected tower cannot reach close to itself: the ground there darker, edged in its colour. */
    private static void paintDeadZone(Graphics2D g2, TowerSpriteDraw sprite, int scale, Color identity) {
        float r = sprite.minimumRangeReal();
        if (r <= 0f) {
            return;
        }
        GroundMarks.deadZone(g2, sprite.centerX(), sprite.centerY(), r / scale, scale,
                ColorAlpha.withAlpha(DEAD_ZONE_FLOOR, Math.round(255 * DEAD_ZONE_ALPHA)),
                ColorAlpha.withAlpha(BeingPainter.mix(identity, Color.BLACK, DEAD_ZONE_EDGE_DARK),
                        Math.round(255 * DEAD_ZONE_EDGE_ALPHA)));
    }

    /** The arrow over a tower that can buy its next upgrade, bobbing gently, the same whichever tier it is in. */
    public void paintUpgradeArrow(Graphics2D g2, TowerSpriteDraw sprite, int scale) {
        float h = Math.max(UPGRADE_ARROW_LEAST, scale * UPGRADE_ARROW_HEIGHT);
        float bob = (float) (UPGRADE_ARROW_BOB * h * Math.sin(sprite.lifeSeconds() * UPGRADE_ARROW_PACE));
        Symbols.arrow(g2, EffectLooks.color(EffectLook.UPGRADE_READY), sprite.centerX(),
                sprite.centerY() - scale * UPGRADE_ARROW_LIFT + bob, h);
    }

    /** The arrow round the pen's origin, {@code scale} pixels to a cell; the art sheets draw it with a scale of 1. */
    static void paintUpgradeArrow(Graphics2D g2, int scale, Color fill) {
        Symbols.arrow(g2, fill, 0f, 0f, scale * UPGRADE_ARROW_HEIGHT);
    }

    /** The gold coin at the foot of a tower that still sells back in full. */
    static void paintRefundCoin(Graphics2D g2, RefundMarkDraw mark) {
        Symbols.coin(g2, EffectLooks.color(EffectLook.REFUND_COIN), mark.x(), mark.y(), mark.height(), 0f);
    }
}
