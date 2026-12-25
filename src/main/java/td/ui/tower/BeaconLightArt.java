package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.Hud;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.LightArc;
import td.ui.render.LightEdgeDraw;
import td.ui.render.LitEnemyDraw;
import td.ui.render.PointedOutDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * The Beacon's light in board pixels: its edge as it stirs, and an enemy standing in it, lit from the Beacon. What each
 * shows at full strength is a kept picture placed at its strength; only the highlight travelling round the rim is drawn
 * live.
 */
final class BeaconLightArt {

    /** How the edge's moment is shaped: it grows for this share, holds to the second, then fades. */
    private static final float GROW_SHARE = 0.4f;
    private static final float FADE_IN_SHARE = 0.2f;
    private static final float FADE_OUT_FROM = 0.6f;
    /** The highlight that travels once round the rim finishes its turn by this share, and is this wide, in radians. */
    private static final float SWEEP_SHARE = 0.8f;
    private static final float SWEEP_WIDTH = 0.55f;
    /** The rim's soft layers: stroke width in cells, then opacity. */
    private static final float[] RIM_WIDTH_CELLS = {0.135f, 0.068f, 0.023f};
    private static final float[] RIM_ALPHA = {0.06f, 0.10f, 0.55f};
    private static final float POOL_CENTRE_ALPHA = 0.10f;
    private static final float POOL_EDGE_ALPHA = 0.05f;
    private static final int PRISM_SEGMENTS = 72;
    /** How wide a Lit tower's colour spreads round the rim, in radians. */
    private static final float PRISM_SPREAD = 0.62f;

    /**
     * A lit enemy's pool, in its body's radius: where the feet stand below its middle, the pool's radius on the ground,
     * how far it leans toward the Beacon, and how far toward it its glow is brightest and reaches from there.
     */
    private static final float FEET = 0.6f;
    private static final float POOL_RADIUS = 1.25f;
    private static final float POOL_LEAN = 0.7f;
    private static final float GLOW_FROM = 1.25f;
    private static final float GLOW_REACH = 2.1f;
    /** How the ground is foreshortened under an enemy: its height over its width. */
    private static final float POOL_TILT = 0.45f;
    private static final float POOL_ALPHA = 0.75f;
    /** How far the pool's light leans from pale toward the lamp's warm colour. */
    private static final float POOL_WARMTH = 0.3f;
    /** Body radii a kept pool is drawn at are this many board pixels apart. */
    private static final float RADIUS_STEP = 0.5f;
    /** A held enemy's spot, in its body's radius, and its strength. */
    private static final float SPOT_RADIUS = 1.5f;
    private static final float SPOT_ALPHA = 0.5f;
    /** The four corners round a pointed-out enemy: how far out they lie, in its body's radius, and how long, in degrees. */
    private static final float CORNER_OUT = 1.9f;
    private static final float CORNER_LENGTH = 40f;
    private static final Stroke CORNER_EDGE = new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke CORNER_LINE = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Color CORNER_DARK = new Color(0, 0, 0, 130);
    /** A lit enemy's picture is kept for this many directions to the Beacon. */
    private static final int POOL_DIRECTIONS = 96;

    /** The edge's pool and rim are kept per radius step while it grows, so a stirring light walks few pictures. */
    private static final int GROW_STEPS = 8;

    /** A kept edge: the light's full radius, the step it has grown to and the marks its Prism rim leans to. */
    private record EdgeLook(float radius, int grown, List<LightArc> arcs) {
    }

    /**
     * A kept lit enemy's picture: its body's radius in steps, its direction step toward the Beacon and the look of the
     * Spotlight that holds it.
     */
    private record LitLook(int size, int step, boolean held) {
    }

    private BeaconLightArt() {
    }

    static void edge(Graphics2D g2, LightEdgeDraw edge) {
        float progress = edge.progress();
        float envelope = progress < FADE_IN_SHARE ? progress / FADE_IN_SHARE
                : progress < FADE_OUT_FROM ? 1f : 1f - (progress - FADE_OUT_FROM) / (1f - FADE_OUT_FROM);
        int grown = Math.max(1, (int) Math.ceil(easeOut(progress / GROW_SHARE) * GROW_STEPS));
        float radius = edge.radius() * grown / GROW_STEPS;
        if (radius < 1f || envelope <= 0f) {
            return;
        }
        Color warm = EffectLooks.color(EffectLook.LIGHT);
        Color high = EffectLooks.color(EffectLook.LIGHT_HIGH);
        float cell = edge.radius() / 2.5f;
        float cx = edge.centerX();
        float cy = edge.centerY();
        List<LightArc> arcs = edge.arcs();
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, envelope)));
        Stamps.paint(g2, new EdgeLook(edge.radius(), grown, arcs), cx, cy, radius + RIM_WIDTH_CELLS[0] * cell, g -> {
            g.setPaint(new RadialGradientPaint(new Point2D.Float(0f, 0f), radius, new float[]{0f, 0.7f, 1f},
                    new Color[]{alpha(high, POOL_CENTRE_ALPHA), alpha(warm, POOL_EDGE_ALPHA * 0.6f),
                            alpha(warm, POOL_EDGE_ALPHA * 1.8f)}));
            g.fill(new Ellipse2D.Float(-radius, -radius, 2 * radius, 2 * radius));
            if (arcs.isEmpty()) {
                warmRim(g, radius, cell, warm);
            } else {
                prismRim(g, radius, cell, arcs, warm);
            }
        });
        g2.setComposite(composite);
        double sweep = -Math.PI / 2 + 2 * Math.PI * Math.min(1f, progress / SWEEP_SHARE);
        float sweeping = progress < SWEEP_SHARE ? 1f : 0.3f;
        Color glint = arcs.isEmpty() ? high : blendAt(sweep, arcs, warm);
        sweepOf(g2, cx, cy, radius, cell, envelope * sweeping, sweep, glint);
    }

    /** The warm rim, in soft layers round the pool: kept with it. */
    private static void warmRim(Graphics2D g, float radius, float cell, Color warm) {
        for (int pass = 0; pass < RIM_WIDTH_CELLS.length; pass++) {
            g.setStroke(new BasicStroke(RIM_WIDTH_CELLS[pass] * cell * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(alpha(warm, RIM_ALPHA[pass] * 0.55f));
            g.draw(new Ellipse2D.Float(-radius, -radius, 2 * radius, 2 * radius));
        }
    }

    /** Prism: the rim leaning toward each Lit tower's mark at its bearing, kept with the pool. */
    private static void prismRim(Graphics2D g, float radius, float cell, List<LightArc> arcs, Color warm) {
        double step = 2 * Math.PI / PRISM_SEGMENTS;
        for (int pass = 0; pass < RIM_WIDTH_CELLS.length; pass++) {
            g.setStroke(new BasicStroke(RIM_WIDTH_CELLS[pass] * cell * 2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < PRISM_SEGMENTS; i++) {
                double a0 = step * i - Math.PI;
                g.setColor(alpha(blendAt(a0, arcs, warm), RIM_ALPHA[pass] * 0.55f));
                g.draw(new Arc2D.Double(-radius, -radius, 2 * radius, 2 * radius, -Math.toDegrees(a0),
                        -Math.toDegrees(step) * 1.4, Arc2D.OPEN));
            }
        }
    }

    /**
     * The highlight travelling once round the rim, at {@code strength}: the one part of the edge drawn live, so only its
     * two narrower layers, the wide soft one being the dear stroke.
     */
    private static void sweepOf(Graphics2D g2, float cx, float cy, float radius, float cell, float strength,
            double sweep, Color glint) {
        if (strength <= 0f) {
            return;
        }
        Stroke stroke = g2.getStroke();
        double start = Math.toDegrees(-sweep) - Math.toDegrees(SWEEP_WIDTH);
        for (int pass = 1; pass < RIM_WIDTH_CELLS.length; pass++) {
            g2.setStroke(new BasicStroke(RIM_WIDTH_CELLS[pass] * cell * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(alpha(glint, RIM_ALPHA[pass] * strength));
            g2.draw(new Arc2D.Double(cx - radius, cy - radius, 2 * radius, 2 * radius, start,
                    2 * Math.toDegrees(SWEEP_WIDTH), Arc2D.OPEN));
        }
        g2.setStroke(stroke);
    }

    /** The rim's colour at {@code angle}: the warm light, leaning toward each Lit tower's mark the nearer it is. */
    private static Color blendAt(double angle, List<LightArc> arcs, Color warm) {
        double minShare = 0.35;
        double r = warm.getRed() * minShare;
        double g = warm.getGreen() * minShare;
        double b = warm.getBlue() * minShare;
        double weight = minShare;
        for (LightArc arc : arcs) {
            Color mark = MarkerLooks.color(arc.look());
            double k = Math.exp(-Math.pow(angularDistance(angle, arc.angleRadians()) / PRISM_SPREAD, 2));
            r += mark.getRed() * k;
            g += mark.getGreen() * k;
            b += mark.getBlue() * k;
            weight += k;
        }
        return new Color((int) (r / weight), (int) (g / weight), (int) (b / weight));
    }

    /**
     * An enemy in the light: a pool of lamplight round its feet that leans toward the Beacon and is brightest on that
     * side. One kept picture a direction and body size, placed at the light's strength there.
     */
    static void litEnemy(Graphics2D g2, LitEnemyDraw lit) {
        float k = Math.min(1f, lit.light());
        if (k <= 0f || lit.radius() <= 0f) {
            return;
        }
        int step = Math.floorMod(Math.round(lit.toward() / (float) (2 * Math.PI) * POOL_DIRECTIONS), POOL_DIRECTIONS);
        int size = Math.max(1, Math.round(lit.radius() / RADIUS_STEP));
        float radius = size * RADIUS_STEP;
        double toward = 2 * Math.PI * step / POOL_DIRECTIONS;
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, k));
        float reach = Math.max(POOL_RADIUS + POOL_LEAN, SPOT_RADIUS) * radius + 1f;
        boolean held = lit.held();
        Stamps.paint(g2, new LitLook(size, step, held), lit.x(), lit.y(), -reach, FEET * radius - reach * POOL_TILT, reach,
                FEET * radius + reach * POOL_TILT, g -> {
                    litPicture(g, radius, toward);
                    if (held) {
                        spot(g, radius);
                    }
                });
        g2.setComposite(composite);
    }

    /** The lit enemy's pool at full strength, round feet {@code radius} below the body's middle. */
    private static void litPicture(Graphics2D g2, float radius, double toward) {
        Color light = Hud.mix(EffectLooks.color(EffectLook.LIGHT_HIGH), EffectLooks.color(EffectLook.LIGHT), POOL_WARMTH);
        double cos = Math.cos(toward);
        double sin = Math.sin(toward);
        AffineTransform board = g2.getTransform();
        g2.translate(0, FEET * radius);
        g2.scale(radius, radius * POOL_TILT);
        Point2D.Float glow = new Point2D.Float((float) cos * GLOW_FROM, (float) sin * GLOW_FROM);
        g2.setPaint(new RadialGradientPaint(glow, GLOW_REACH, new float[]{0f, 0.5f, 1f},
                new Color[]{alpha(light, POOL_ALPHA), alpha(light, POOL_ALPHA * 0.4f), alpha(light, 0f)}));
        float cx = (float) cos * POOL_LEAN;
        float cy = (float) sin * POOL_LEAN;
        g2.fill(new Ellipse2D.Float(cx - POOL_RADIUS, cy - POOL_RADIUS, 2 * POOL_RADIUS, 2 * POOL_RADIUS));
        g2.setTransform(board);
    }

    /**
     * The spot of light a Spotlight holds its enemy in, round its feet.
     */
    private static void spot(Graphics2D g2, float radius) {
        Color colour = EffectLooks.color(EffectLook.SPOTLIGHT);
        float size = SPOT_RADIUS;
        AffineTransform board = g2.getTransform();
        g2.translate(0, FEET * radius);
        g2.scale(radius, radius * POOL_TILT);
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(0f, 0f), size, new float[]{0f, 0.6f, 1f},
                new Color[]{alpha(colour, SPOT_ALPHA), alpha(colour, SPOT_ALPHA * 0.7f), alpha(colour, 0f)}));
        g2.fill(new Ellipse2D.Float(-size, -size, 2 * size, 2 * size));
        g2.setTransform(board);
    }

    /** Four corners round the enemy the player points out, in the lamp's warm light over a dark edge. */
    static void pointedOut(Graphics2D g2, PointedOutDraw mark) {
        float r = mark.radius() * CORNER_OUT;
        Stroke before = g2.getStroke();
        for (int corner = 0; corner < 4; corner++) {
            Arc2D.Float arc = new Arc2D.Float(mark.x() - r, mark.y() - r, 2 * r, 2 * r,
                    45f + 90f * corner - CORNER_LENGTH / 2, CORNER_LENGTH, Arc2D.OPEN);
            g2.setStroke(CORNER_EDGE);
            g2.setColor(CORNER_DARK);
            g2.draw(arc);
            g2.setStroke(CORNER_LINE);
            g2.setColor(EffectLooks.color(EffectLook.LIGHT_HIGH));
            g2.draw(arc);
        }
        g2.setStroke(before);
    }

    private static float easeOut(float x) {
        float c = Math.clamp(x, 0f, 1f);
        return 1f - (float) Math.pow(1f - c, 3);
    }

    private static double angularDistance(double a, double b) {
        double d = Math.abs(a - b) % (2 * Math.PI);
        return d > Math.PI ? 2 * Math.PI - d : d;
    }

    private static Color alpha(Color base, float opacity) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.round(Math.clamp(opacity, 0f, 1f) * 255));
    }
}
