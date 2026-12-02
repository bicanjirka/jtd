package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.GlyphShapes;
import td.ui.paint.GroundMarks;
import td.ui.paint.Hud;
import td.ui.paint.MarkerLooks;
import td.ui.paint.RoleColors;
import td.ui.paint.Stamps;
import td.ui.render.BeamDraw;
import td.ui.render.EffectLook;
import td.ui.render.IceWakeDraw;
import td.ui.render.RingDraw;
import td.ui.render.TowerStatusDraw;
import td.ui.render.TracerDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.EnumMap;
import java.util.Map;

/** Paints the tower effects drawn as strokes and fills: beams, rays and arcs, what flies short, rings and status marks. */
final class TowerStrokePainter {

    /** How a beam of a look is drawn: a plain line unless its look is listed here. */
    private static final Map<EffectLook, BeamStyle> BEAM_STYLES = new EnumMap<>(Map.of(EffectLook.REVEAL_RAY, BeamStyle.RAY,
            EffectLook.SPOTLIGHT, BeamStyle.SPOTLIGHT, EffectLook.SPOTLIGHT_EMBER, BeamStyle.SPOTLIGHT,
            EffectLook.SPOTLIGHT_GOLD, BeamStyle.SPOTLIGHT, EffectLook.ARC, BeamStyle.LIGHTNING));
    /** The thinnest line drawn, in board pixels. */
    private static final float HAIRLINE = 1f;
    /** A reveal ray's halo and hairline, in its stroke's width, and the faint light where it lands. */
    private static final float RAY_HALO_WIDTH = 1.5f;
    private static final float RAY_HALO_ALPHA = 0.2f;
    private static final float RAY_LINE_WIDTH = 0.35f;
    private static final float RAY_POOL = 7f;
    private static final float RAY_POOL_ALPHA = 0.5f;
    /** The Spotlight's band, in its stroke's width at the lantern and at the enemy; where its brighter part starts. */
    private static final float SPOTLIGHT_NEAR = 0.17f;
    private static final float SPOTLIGHT_FAR = 0.57f;
    private static final float SPOTLIGHT_ALPHA = 0.14f;
    private static final float SPOTLIGHT_BRIGHT_FROM = 0.45f;
    private static final float SPOTLIGHT_THREAD_ALPHA = 0.4f;
    private static final float SPOTLIGHT_POOL = 2.5f;
    private static final float SPOTLIGHT_POOL_ALPHA = 0.45f;
    /** An arc's halo, its body and its white core, in its stroke's width, and how strong each is. */
    private static final float ARC_HALO_WIDTH = 3.5f;
    private static final float ARC_HALO_ALPHA = 0.16f;
    private static final float ARC_BODY_WIDTH = 1.4f;
    private static final float ARC_BODY_ALPHA = 0.75f;
    private static final float ARC_CORE_WIDTH = 0.55f;
    private static final float ARC_CORE_ALPHA = 0.95f;
    /** A stretch of lightning is kept in lengths this many board pixels apart. */
    private static final float ARC_LENGTH_STEP = 2f;
    /** A bead flying home: its tail's strength, its halo and its lamp, in its stroke's width. */
    private static final float BEAD_TAIL_ALPHA = 0.45f;
    private static final float BEAD_HALO = 4f;
    private static final float BEAD_HALO_ALPHA = 0.6f;
    private static final float BEAD_SIZE = 0.9f;
    /** A fragment's sliver: its half-width in its stroke's width, and how far back from its head it is widest. */
    private static final float SLIVER_WIDTH = 0.7f;
    private static final float SLIVER_WAIST = 0.3f;

    /** How a beam is drawn: a plain line, a ray over a halo, a widening beam of light, or a ribbon of lightning. */
    private enum BeamStyle {
        LINE,
        RAY,
        SPOTLIGHT,
        LIGHTNING
    }

    void paintIceWake(Graphics2D g2, IceWakeDraw wake) {
        IceWakeArt.paint(g2, wake);
    }

    /** A ring on the ground, kept as a picture per radius step, a cell of {@code scale} pixels. */
    void paintRing(Graphics2D g2, RingDraw ring, int scale) {
        if (ring.radius() <= 0) {
            return;
        }
        Color color = RoleColors.colorFor(ring.role());
        GroundMarks.ring(g2, ring.centerX(), ring.centerY(), ring.radius() / scale, scale, color,
                ring.alpha() * color.getAlpha() / 255f);
    }

    /**
     * A line a tower draws to an enemy, in its look's hand: a Beacon's reveal ray a hairline over a faint halo, its
     * Spotlight a soft band widening onto the enemy it holds, a Stormcaller's arc a flat ribbon of lightning with a
     * halo, white at its core; any other a plain line.
     */
    void paintBeam(Graphics2D g2, BeamDraw beam) {
        Stroke defaultStroke = g2.getStroke();
        Line2D.Float line = new Line2D.Float(beam.fromX(), beam.fromY(), beam.toX(), beam.toY());
        Color color = EffectLooks.color(beam.look());
        float width = beam.strokeWidth();
        float alpha = beam.alpha();
        switch (BEAM_STYLES.getOrDefault(beam.look(), BeamStyle.LINE)) {
            case RAY -> {
                stroke(g2, line, width * RAY_HALO_WIDTH, EffectLooks.color(EffectLook.LIGHT), RAY_HALO_ALPHA * alpha);
                stroke(g2, line, Math.max(HAIRLINE, width * RAY_LINE_WIDTH), color, alpha);
                Glows.paint(g2, beam.toX(), beam.toY(), width * RAY_POOL, EffectLooks.color(EffectLook.LIGHT_HIGH),
                        RAY_POOL_ALPHA * alpha);
            }
            case SPOTLIGHT -> spotlight(g2, beam, color);
            case LIGHTNING -> lightning(g2, beam, color);
            case LINE -> stroke(g2, line, width, color, alpha);
        }
        g2.setStroke(defaultStroke);
    }

    /** What names a kept stretch of lightning: its colour, its stroke's width and its length in steps. */
    private record ArcLook(int rgb, float width, int lengthSteps) {
    }

    /**
     * A stretch of lightning from end to end: a picture kept per length step, turned and stretched onto its ends, since
     * three strokes for each stretch of every bolt every frame was a quarter of a storm's paint. Its layers lie over one
     * another, so it fades by the strength of its core.
     */
    private static void lightning(Graphics2D g2, BeamDraw beam, Color color) {
        float alpha = Math.min(1f, beam.alpha());
        float dx = beam.toX() - beam.fromX();
        float dy = beam.toY() - beam.fromY();
        float length = (float) Math.hypot(dx, dy);
        if (alpha <= 0f || length <= 0f) {
            return;
        }
        float width = beam.strokeWidth();
        int steps = Math.max(1, Math.round(length / ARC_LENGTH_STEP));
        float kept = steps * ARC_LENGTH_STEP;
        float half = width * ARC_HALO_WIDTH / 2 + 1;
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, arcStrength(alpha) / arcStrength(1f)));
        Stamps.paintTurned(g2, new ArcLook(color.getRGB(), width, steps), beam.fromX(), beam.fromY(), Math.atan2(dy, dx),
                length / kept, -half, -half, kept + half, half, g -> {
                    Line2D.Float line = new Line2D.Float(0f, 0f, kept, 0f);
                    stroke(g, line, width * ARC_HALO_WIDTH, color, ARC_HALO_ALPHA);
                    stroke(g, line, width * ARC_BODY_WIDTH, Hud.mix(color, Color.WHITE, 0.3f), ARC_BODY_ALPHA);
                    stroke(g, line, Math.max(HAIRLINE, width * ARC_CORE_WIDTH), Color.WHITE, ARC_CORE_ALPHA);
                });
        g2.setComposite(composite);
    }

    /** How opaque an arc's core is where its halo, body and core lie over one another, each at {@code alpha}. */
    private static float arcStrength(float alpha) {
        return 1f - (1f - ARC_HALO_ALPHA * alpha) * (1f - ARC_BODY_ALPHA * alpha) * (1f - ARC_CORE_ALPHA * alpha);
    }

    /** A line {@code width} across in {@code color}, its own opacity scaled by {@code alpha}. */
    private static void stroke(Graphics2D g2, Line2D.Float line, float width, Color color, float alpha) {
        if (alpha <= 0f) {
            return;
        }
        g2.setColor(ColorAlpha.scaleAlpha(color, Math.min(1f, alpha)));
        g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);
    }

    /**
     * The Spotlight's beam: a soft band from the lantern widening onto the enemy, brighter in its far part, a paler
     * thread down its middle and a lit pool round the enemy; steady while it holds.
     */
    private static void spotlight(Graphics2D g2, BeamDraw beam, Color color) {
        float dx = beam.toX() - beam.fromX();
        float dy = beam.toY() - beam.fromY();
        float length = (float) Math.hypot(dx, dy);
        if (length < 1f) {
            return;
        }
        float nx = -dy / length;
        float ny = dx / length;
        float near = beam.strokeWidth() * SPOTLIGHT_NEAR;
        float far = beam.strokeWidth() * SPOTLIGHT_FAR;
        Color opaque = new Color(color.getRGB() & 0xffffff);
        g2.setColor(ColorAlpha.scaleAlpha(opaque, SPOTLIGHT_ALPHA));
        g2.fill(band(beam.fromX(), beam.fromY(), beam.toX(), beam.toY(), nx, ny, near, far));
        float midX = beam.fromX() + dx * SPOTLIGHT_BRIGHT_FROM;
        float midY = beam.fromY() + dy * SPOTLIGHT_BRIGHT_FROM;
        float midWidth = near + (far - near) * SPOTLIGHT_BRIGHT_FROM;
        g2.fill(band(midX, midY, beam.toX(), beam.toY(), nx, ny, midWidth, far));
        stroke(g2, new Line2D.Float(beam.fromX(), beam.fromY(), beam.toX(), beam.toY()), HAIRLINE,
                Hud.mix(opaque, Color.WHITE, 0.5f), SPOTLIGHT_THREAD_ALPHA);
        Glows.paint(g2, beam.toX(), beam.toY(), far * SPOTLIGHT_POOL, opaque, SPOTLIGHT_POOL_ALPHA);
    }

    /** A band from one point to another, {@code near} to each side at its start and {@code far} at its end. */
    private static Path2D.Float band(float x0, float y0, float x1, float y1, float nx, float ny, float near, float far) {
        Path2D.Float band = new Path2D.Float();
        band.moveTo(x0 + nx * near, y0 + ny * near);
        band.lineTo(x1 + nx * far, y1 + ny * far);
        band.lineTo(x1 - nx * far, y1 - ny * far);
        band.lineTo(x0 - nx * near, y0 - ny * near);
        band.closePath();
        return band;
    }

    /**
     * What flies straight and short: a spark or a soul flying home (one look at both ends) a lamp bead with a short
     * tail; a fragment of shrapnel or shatter a sliver of its material, lit along one side, tapering to its back.
     */
    void paintTracer(Graphics2D g2, TracerDraw tracer) {
        float alpha = Math.clamp(tracer.alpha(), 0f, 1f);
        if (alpha <= 0f) {
            return;
        }
        float dx = tracer.toX() - tracer.fromX();
        float dy = tracer.toY() - tracer.fromY();
        float length = (float) Math.hypot(dx, dy);
        if (length < 0.5f) {
            return;
        }
        float ux = dx / length;
        float uy = dy / length;
        Color head = EffectLooks.color(tracer.head());
        float width = tracer.strokeWidth();
        if (tracer.tail() == tracer.head()) {
            g2.setColor(ColorAlpha.scaleAlpha(head, BEAD_TAIL_ALPHA * alpha));
            g2.fill(band(tracer.fromX(), tracer.fromY(), tracer.toX(), tracer.toY(), -uy, ux, 0f, width * 0.5f));
            Glows.paint(g2, tracer.toX(), tracer.toY(), width * BEAD_HALO, head, BEAD_HALO_ALPHA * alpha);
            float bead = width * BEAD_SIZE;
            g2.setColor(ColorAlpha.scaleAlpha(Hud.mix(head, Color.WHITE, 0.5f), alpha));
            g2.fill(new Ellipse2D.Float(tracer.toX() - bead, tracer.toY() - bead, bead * 2, bead * 2));
            return;
        }
        Color tail = EffectLooks.color(tracer.tail());
        float side = width * SLIVER_WIDTH;
        g2.setColor(ColorAlpha.scaleAlpha(Hud.mix(tail, Color.BLACK, 0.2f), alpha));
        g2.fill(sliver(tracer, -uy, ux, side, -side));
        g2.setColor(ColorAlpha.scaleAlpha(Hud.mix(head, Color.WHITE, 0.25f), alpha));
        g2.fill(sliver(tracer, -uy, ux, side, 0f));
    }

    /** A sliver from the tracer's back to its head, widest a third of the way from its head, between two sides. */
    private static Path2D.Float sliver(TracerDraw tracer, float nx, float ny, float left, float right) {
        float waistX = tracer.toX() + (tracer.fromX() - tracer.toX()) * SLIVER_WAIST;
        float waistY = tracer.toY() + (tracer.fromY() - tracer.toY()) * SLIVER_WAIST;
        Path2D.Float sliver = new Path2D.Float();
        sliver.moveTo(tracer.fromX(), tracer.fromY());
        sliver.lineTo(waistX - nx * left, waistY - ny * left);
        sliver.lineTo(tracer.toX(), tracer.toY());
        sliver.lineTo(waistX - nx * right, waistY - ny * right);
        sliver.closePath();
        return sliver;
    }

    /** A small filled diamond beside a tower for a status it carries. */
    void paintTowerStatus(Graphics2D g2, TowerStatusDraw status) {
        AffineTransform save = g2.getTransform();
        g2.translate(status.x(), status.y());
        g2.setColor(MarkerLooks.color(status.look()));
        g2.fill(GlyphShapes.diamondShape(status.scale()));
        g2.setTransform(save);
    }
}
