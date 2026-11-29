package td.ui;

import td.ui.render.Palette;
import td.ui.render.ZoneArcDraw;
import td.ui.render.ZoneDraw;
import td.ui.render.ZonePatchDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Paints the ground zones and fields: each patch's ground, kept while it lies still, and what lies or stands on it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ZonePainter {

    private static final int ZONE_FILL_ALPHA = 80;
    /** An Obelisk's field is fainter than a zone: it lies under every fight it holds. */
    private static final int FIELD_FILL_ALPHA = 41;
    private static final Color GRAVITY_WELL = new Color(0x1c2c5c);
    private static final int GRAVITY_WELL_ALPHA = 215;
    private static final float GRAVITY_WELL_SHARE = 0.8f;
    private static final int ZONE_EDGE_ALPHA = 95;
    /** Round caps, so the arcs of a patch's outline join without a notch where two rims cross. */
    private static final Stroke ZONE_EDGE_STROKE = new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final double ZONE_EDGE_REACH = 1.5;
    /**
     * A patch is fainter in its middle than at its edge: the fill is this share of the patch's alpha, and the rest
     * builds up in soft bands along the outline, widest first, so the patch reads as soft while its thin edge line
     * still says where it ends.
     */
    private static final float ZONE_CENTRE_SHARE = 0.55f;
    private static final float[] ZONE_SOFT_WIDTHS = {10f};
    private static final float SPARK_SIZE_STEPS = 2f;
    private static final int SPARK_ALPHA_STEP = 16;
    private static final Tones ZONE_MINE_CASING = Tones.of(new Color(72, 74, 88));
    private static final Color ZONE_MINE_LIT = new Color(255, 70, 70);
    private static final Color ZONE_MINE_UNLIT = new Color(110, 30, 30);
    private static final int ZONE_FALLOUT_BLADES = 3;
    private static final float STANDING_ONE_STEP_HEIGHT = 3f;
    /** The lit rim's width, as a share of the height it belongs to. */
    private static final float STANDING_RIM = 0.3f;
    private static final float STANDING_RIM_MIN = 1f;

    private final KeptPatches keptPatches;

    ZonePainter(KeptPatches keptPatches) {
        this.keptPatches = keptPatches;
    }

    /** One patch on the floor: a payload ground in its own art, any other from its kept picture with what lies on it. */
    void paintPatch(Graphics2D g2, ZonePatchDraw patch, int scale, SceneLight light) {
        if (GroundArt.draws(patch.palette())) {
            GroundArt.paint(g2, patch, scale);
        } else {
            this.keptPatches.paint(g2, patch, ZONE_EDGE_REACH, ZonePainter::paintZoneGround);
            this.paintZoneDetails(g2, patch, light);
        }
    }

    /** Forgets the kept pictures this frame didn't paint. Call once a frame is painted. */
    void endFrame() {
        this.keptPatches.endFrame();
    }

    /**
     * A translucent patch with a pattern of its own on each disc: flames that flicker, glossy tar with bubbles, frost
     * with crossed crystal lines. The discs go on one path and fill once, and the outline's arcs on another and stroke
     * once, so neither grows darker where its parts overlap.
     */
    private static void paintZoneGround(Graphics2D g2, ZonePatchDraw patch) {
        Color base = Java2DFrameRenderer.colorFor(patch.palette());
        Path2D ground = new Path2D.Float(Path2D.WIND_NON_ZERO);
        for (ZoneDraw zone : patch.discs()) {
            float r = zone.radius();
            ground.append(new Ellipse2D.Float(zone.centerX() - r, zone.centerY() - r, r * 2, r * 2), false);
        }
        int alpha = zoneFillAlpha(patch.palette());
        g2.setColor(ColorAlpha.withAlpha(base, Math.round(alpha * ZONE_CENTRE_SHARE)));
        g2.fill(ground);
        Stroke defaultStroke = g2.getStroke();
        Path2D edge = new Path2D.Float(Path2D.WIND_NON_ZERO);
        for (ZoneArcDraw arc : patch.edge()) {
            float r = arc.radius();
            edge.append(new Arc2D.Float(arc.centerX() - r, arc.centerY() - r, r * 2, r * 2,
                    (float) -Math.toDegrees(arc.startRadians()), (float) -Math.toDegrees(arc.sweepRadians()), Arc2D.OPEN), false);
        }
        Shape clip = g2.getClip();
        g2.clip(ground);
        g2.setColor(ColorAlpha.withAlpha(base, Math.round(alpha * (1 - ZONE_CENTRE_SHARE) / ZONE_SOFT_WIDTHS.length)));
        for (float width : ZONE_SOFT_WIDTHS) {
            g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(edge);
        }
        g2.setClip(clip);
        g2.setStroke(ZONE_EDGE_STROKE);
        g2.setColor(ColorAlpha.withAlpha(base, ZONE_EDGE_ALPHA));
        g2.draw(edge);
        g2.setStroke(defaultStroke);
    }

    /** What lies on each disc of a patch, over its ground; what stands on one is painted in the scene. */
    private void paintZoneDetails(Graphics2D g2, ZonePatchDraw patch, SceneLight light) {
        if (ZoneFrameBuilder.stands(patch.palette())) {
            return;
        }
        for (ZoneDraw zone : patch.discs()) {
            this.paintDetail(g2, patch.palette(), zone, light);
        }
    }

    /** A Burden field reads heavier; every other field is fainter than a zone. */
    private static int zoneFillAlpha(Palette look) {
        if (look == Palette.ZONE_FIELD_BURDEN) {
            return 2 * FIELD_FILL_ALPHA;
        }
        if (look == Palette.ZONE_FIELD || look == Palette.ZONE_FIELD_GRAVITY || look == Palette.ZONE_FIELD_UMBRA) {
            return FIELD_FILL_ALPHA;
        }
        return ZONE_FILL_ALPHA;
    }

    /** What lies or stands on one disc of a zone of {@code look}; most zones have nothing. */
    void paintDetail(Graphics2D g2, Palette look, ZoneDraw zone, SceneLight light) {
        float fade = zone.fade();
        if (look == Palette.ZONE_FIELD_GRAVITY) {
            paintGravityWell(g2, zone);
        } else if (look == Palette.ZONE_FALLOUT) {
            paintZoneFallout(g2, zone, fade);
        } else if (look == Palette.ZONE_WARD) {
            paintZoneMine(g2, zone, fade, light);
        } else if (look == Palette.ZONE_FLARE) {
            paintZoneSpark(g2, zone, fade);
        }
    }

    /** A Gravity field darkens toward its stone. */
    private static void paintGravityWell(Graphics2D g2, ZoneDraw zone) {
        float r = zone.radius() * GRAVITY_WELL_SHARE;
        g2.setPaint(new RadialGradientPaint(zone.centerX(), zone.centerY(), r, new float[]{0f, 1f},
                new Color[]{ColorAlpha.withAlpha(GRAVITY_WELL, GRAVITY_WELL_ALPHA), ColorAlpha.withAlpha(GRAVITY_WELL, 0)}));
        g2.fill(new Ellipse2D.Float(zone.centerX() - r, zone.centerY() - r, r * 2, r * 2));
    }

    /** Three fan blades turning slowly: the radiation sign. */
    private static void paintZoneFallout(Graphics2D g2, ZoneDraw zone, float fade) {
        float r = zone.radius() * 0.7f;
        g2.setColor(ColorAlpha.withAlpha(new Color(30, 40, 10), Math.round(150 * fade)));
        for (int i = 0; i < ZONE_FALLOUT_BLADES; i++) {
            double start = Math.toDegrees(zone.phase() * 0.8 + i * 2 * Math.PI / ZONE_FALLOUT_BLADES);
            g2.fill(new Arc2D.Float(zone.centerX() - r, zone.centerY() - r, r * 2, r * 2, (float) start, 60f, Arc2D.PIE));
        }
    }

    /** One small four-point spark in a faint glow, calm beside the payload grounds: it only flickers a little. */
    private static void paintZoneSpark(Graphics2D g2, ZoneDraw zone, float fade) {
        float glow = zone.radius() * 0.6f;
        float flicker = 0.85f + 0.15f * (float) Math.sin(zone.phase() * 5);
        Color warm = Java2DFrameRenderer.colorFor(Palette.ZONE_FLARE);
        Glows.paint(g2, zone.centerX(), zone.centerY(), glow, warm, 110 * fade * flicker / 255f);
        // The star flickers and fades in steps, so its few pictures are kept.
        float spark = Math.round(zone.radius() * 0.18f * flicker * SPARK_SIZE_STEPS) / SPARK_SIZE_STEPS;
        int alpha = Math.round(255 * fade / SPARK_ALPHA_STEP) * SPARK_ALPHA_STEP;
        if (spark <= 0f || alpha <= 0) {
            return;
        }
        Stamps.paint(g2, new SparkLook(spark, alpha), zone.centerX(), zone.centerY(), spark, g -> {
            float waist = spark * 0.28f;
            Path2D.Float star = new Path2D.Float();
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                float reach = i % 2 == 0 ? spark : waist;
                float px = (float) Math.cos(angle) * reach;
                float py = (float) Math.sin(angle) * reach;
                if (i == 0) {
                    star.moveTo(px, py);
                } else {
                    star.lineTo(px, py);
                }
            }
            star.closePath();
            g.setColor(ColorAlpha.withAlpha(new Color(255, 251, 224), Math.min(255, alpha)));
            g.fill(star);
        });
    }

    private record SparkLook(float size, int alpha) {
    }

    /** A dark casing standing on the ground, with a red light that blinks. */
    private static void paintZoneMine(Graphics2D g2, ZoneDraw zone, float fade, SceneLight sceneLight) {
        float r = zone.radius() * 0.45f;
        Composite composite = g2.getComposite();
        AffineTransform save = g2.getTransform();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(fade, 0f, 1f)));
        g2.translate(zone.centerX(), zone.centerY());
        Shape casing = new Ellipse2D.Float(-r, -r, r * 2, r * 2);
        paintStanding(g2, casing, sceneLight.on(ZONE_MINE_CASING), 0, r * 0.45f);
        g2.setColor(ZONE_MINE_CASING.body());
        g2.fill(casing);
        boolean lit = Math.sin(zone.phase() * 8) > 0;
        float light = r * 0.4f;
        g2.setColor(lit ? ZONE_MINE_LIT : ZONE_MINE_UNLIT);
        g2.fill(new Ellipse2D.Float(-light, -light, light * 2, light * 2));
        g2.setTransform(save);
        g2.setComposite(composite);
    }

    /**
     * What makes a flat shape stand on the board, painted under its top: its side, falling straight down the screen
     * whichever way the shape faces, and a lit rim along its top-left edge. The caller is at the shape's centre.
     */
    private static void paintStanding(Graphics2D g2, Shape top, Tones tones, double facingRadians, float height) {
        AffineTransform centre = g2.getTransform();
        g2.setColor(tones.shade());
        // A low side is one copy of the top; a taller one needs a copy between, or a thin shape would leave a gap.
        int steps = height > STANDING_ONE_STEP_HEIGHT ? 2 : 1;
        for (int step = steps; step >= 1; step--) {
            g2.translate(0, height * step / steps);
            g2.rotate(facingRadians);
            g2.fill(top);
            g2.setTransform(centre);
        }
        float rim = Math.max(STANDING_RIM_MIN, height * STANDING_RIM);
        g2.setColor(tones.highlight());
        g2.translate(-rim, -rim);
        g2.rotate(facingRadians);
        g2.fill(top);
        g2.setTransform(centre);
    }
}
