package td.ui.tower;

import td.ui.paint.EffectLooks;
import td.ui.paint.MarkerLooks;
import td.ui.paint.RoleColors;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.LightArc;
import td.ui.render.LightEdgeDraw;
import td.ui.render.LitEnemyDraw;
import td.ui.render.MarkerLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * The Beacon's light in board pixels: its edge as it stirs, and an enemy standing in it, lit from the top left as the
 * board is. What each shows at full strength is a kept picture placed at its strength; only what travels (the
 * highlight round the rim, the motes in a beam) is drawn live.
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

    /** The direction shadows fall, down and to the right, so the light comes the other way. */
    private static final float[] DOWN = {0.57f, 0.82f};
    private static final float BEAM_LENGTH_CELLS = 1.56f;
    private static final float BEAM_ALPHA = 0.12f;
    private static final float POOL_ALPHA = 0.34f;
    private static final float RIM_LIGHT_ALPHA = 0.6f;
    private static final float BREATH_SECONDS = 2f;
    private static final int POOL_LAYERS = 3;
    private static final int MOTES = 2;
    private static final float MOTE_SECONDS = 2.2f;
    private static final float FRINGE_SECONDS = 0.5f;
    /**
     * The box a lit enemy's picture fills round its feet, in cells (left, top, right, bottom): from the beam's top to the
     * pool's far rim, with the fringe; a square round the beam's length would be mostly clear, and placing every clear
     * pixel of it costs as much as a painted one.
     */
    private static final float[] LIT_BOX_CELLS = {-1.02f, -1.36f, 0.48f, 0.46f};
    /** The same box for a crowded frame, which shows the pool and the rim alone. */
    private static final float[] CROWDED_BOX_CELLS = {-0.38f, -0.28f, 0.48f, 0.36f};

    /** The edge's pool and rim are kept per radius step while it grows, so a stirring light walks few pictures. */
    private static final int GROW_STEPS = 8;

    /** A kept edge: the light's full radius, the step it has grown to and the marks its Prism rim leans to. */
    private record EdgeLook(float radius, int grown, List<LightArc> arcs) {
    }

    /** A kept lit enemy's picture: its cell, whether it shows its beam, and its fringe turned by {@code shift}. */
    private record LitLook(float cell, boolean detailed, List<MarkerLook> fringe, int shift) {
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
     * An enemy in the light: its beam, pool, rim and fringe are one kept picture round its feet, placed at the light's
     * strength there; only the motes drifting down the beam are drawn live.
     */
    static void litEnemy(Graphics2D g2, LitEnemyDraw lit) {
        float cell = lit.cellPixels();
        float breath = 0.85f + 0.15f * (float) Math.sin(2 * Math.PI * lit.seconds() / BREATH_SECONDS + lit.phase());
        float k = Math.min(1f, lit.light() * breath);
        if (k <= 0f) {
            return;
        }
        boolean detailed = !lit.crowded();
        List<MarkerLook> fringe = detailed ? lit.fringe() : List.of();
        int shift = fringe.isEmpty() ? 0 : (int) Math.floor(lit.seconds() / FRINGE_SECONDS) % fringe.size();
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, k));
        float[] box = detailed ? LIT_BOX_CELLS : CROWDED_BOX_CELLS;
        Stamps.paint(g2, new LitLook(cell, detailed, fringe, shift), lit.x(), lit.y(), box[0] * cell, box[1] * cell,
                box[2] * cell, box[3] * cell, g -> litPicture(g, cell, detailed, fringe, shift));
        g2.setComposite(composite);
        if (detailed) {
            Color high = EffectLooks.color(EffectLook.LIGHT_HIGH);
            float length = BEAM_LENGTH_CELLS * cell;
            float ox = -DOWN[0] * length;
            float oy = -DOWN[1] * length;
            for (int m = 0; m < MOTES; m++) {
                float u = (lit.seconds() / MOTE_SECONDS + m / (float) MOTES + lit.phase() * 0.16f) % 1f;
                float sway = (float) Math.sin(u * 9 + m * 2 + lit.phase()) * 0.09f * cell;
                float px = lit.x() + ox * (1 - u) - DOWN[1] * sway;
                float py = lit.y() + oy * (1 - u) + DOWN[0] * sway;
                float a = (float) Math.sin(Math.PI * u) * 0.8f * k;
                g2.setColor(alpha(high, 0.9f * a));
                g2.fill(new Ellipse2D.Float(px - 0.02f * cell, py - 0.02f * cell, 0.04f * cell, 0.04f * cell));
            }
        }
    }

    /** The lit enemy's picture round its feet at full strength: the beam, the pool, the rim and the fringe. */
    private static void litPicture(Graphics2D g2, float cell, boolean detailed, List<MarkerLook> marks, int shift) {
        Color warm = EffectLooks.color(EffectLook.LIGHT);
        Color high = EffectLooks.color(EffectLook.LIGHT_HIGH);
        float length = BEAM_LENGTH_CELLS * cell;
        float ox = -DOWN[0] * length;
        float oy = -DOWN[1] * length;
        float nx = -DOWN[1];
        float ny = DOWN[0];
        float footX = 0.05f * cell;
        float footY = 0.18f * cell;
        if (detailed) {
            float top = 0.07f * cell;
            float bottom = 0.25f * cell;
            Path2D beam = new Path2D.Float();
            beam.moveTo(ox + nx * top, oy + ny * top);
            beam.lineTo(ox - nx * top, oy - ny * top);
            beam.lineTo(footX - nx * bottom, footY - ny * bottom);
            beam.lineTo(footX + nx * bottom, footY + ny * bottom);
            beam.closePath();
            g2.setPaint(new GradientPaint(ox, oy, alpha(high, 0f), 0f, 0f, alpha(high, BEAM_ALPHA)));
            g2.fill(beam);
        }
        float poolX = 0.375f * cell;
        float poolY = 0.135f * cell;
        for (int layer = 0; layer < POOL_LAYERS; layer++) {
            float share = 1f - layer / (float) POOL_LAYERS;
            g2.setColor(alpha(layer == POOL_LAYERS - 1 ? high : warm, POOL_ALPHA * 0.45f));
            g2.fill(new Ellipse2D.Float(footX - poolX * share, footY - poolY * share, 2 * poolX * share, 2 * poolY * share));
        }
        float body = 0.22f * cell;
        g2.setStroke(new BasicStroke(0.06f * cell, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(alpha(warm, 0.12f));
        g2.draw(new Arc2D.Float(-body, -body, 2 * body, 2 * body, 98, 84, Arc2D.OPEN));
        g2.setStroke(new BasicStroke(0.02f * cell, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(alpha(high, RIM_LIGHT_ALPHA));
        g2.draw(new Arc2D.Float(-body, -body, 2 * body, 2 * body, 98, 84, Arc2D.OPEN));
        if (!marks.isEmpty()) {
            fringe(g2, cell, marks, shift, ox, oy, footX, footY);
        }
    }

    /** Prism: the beam's lower edge and the pool's far side split into the marks the light carries. */
    private static void fringe(Graphics2D g2, float cell, List<MarkerLook> marks, int shift, float ox, float oy,
            float footX, float footY) {
        float nx = -DOWN[1];
        float ny = DOWN[0];
        g2.setStroke(new BasicStroke(0.018f * cell));
        for (int i = 0; i < marks.size(); i++) {
            Color mark = RoleColors.colorFor(marks.get((i + shift) % marks.size()));
            float off = (0.25f + i * 0.027f) * cell;
            float topOff = (0.07f + i * 0.007f) * cell;
            g2.setColor(alpha(mark, 0.22f));
            g2.draw(new Line2D.Float(ox + nx * topOff, oy + ny * topOff, footX + nx * off, footY + ny * off));
        }
        float poolX = 0.35f * cell;
        float poolY = 0.125f * cell;
        float span = 360f / (marks.size() * 3f);
        g2.setStroke(new BasicStroke(0.028f * cell));
        for (int i = 0; i < marks.size(); i++) {
            Color mark = RoleColors.colorFor(marks.get((i + shift) % marks.size()));
            float start = -62 + i * (span + 2f);
            g2.setColor(alpha(mark, 0.9f));
            g2.draw(new Arc2D.Float(footX - poolX, footY - poolY, 2 * poolX, 2 * poolY, start, span, Arc2D.OPEN));
        }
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
