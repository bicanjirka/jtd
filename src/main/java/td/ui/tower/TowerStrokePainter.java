package td.ui.tower;

import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.GlyphShapes;
import td.ui.paint.GroundMarks;
import td.ui.paint.Hud;
import td.ui.paint.MarkerLooks;
import td.ui.paint.RoleColors;
import td.ui.render.BeamDraw;
import td.ui.render.EffectLook;
import td.ui.render.IceWakeDraw;
import td.ui.render.RingDraw;
import td.ui.render.TowerStatusDraw;
import td.ui.render.TracerDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/** Paints the tower effects that are plain strokes and fills: beams, tracers, rings and status marks. */
final class TowerStrokePainter {

    /** A tracer is drawn in this many pieces; its back end at this share of the opacity and width of its head. */
    private static final int TRACER_PIECES = 6;
    private static final float TRACER_TAIL_ALPHA = 0.25f;
    private static final float TRACER_TAIL_WIDTH = 0.65f;
    /** An Ice Wake's frost ring: faint, thin and broken into short dashes, in cells. */
    private static final int ICE_WAKE_ALPHA = 120;
    private static final float ICE_WAKE_STROKE_CELLS = 0.035f;
    private static final float[] ICE_WAKE_DASH_CELLS = {0.08f, 0.07f};

    void paintIceWake(Graphics2D g2, IceWakeDraw wake) {
        float[] dash = new float[ICE_WAKE_DASH_CELLS.length];
        for (int i = 0; i < dash.length; i++) {
            dash[i] = ICE_WAKE_DASH_CELLS[i] * wake.unit();
        }
        Stroke defaultStroke = g2.getStroke();
        g2.setColor(ColorAlpha.withAlpha(EffectLooks.color(EffectLook.FROST), ICE_WAKE_ALPHA));
        g2.setStroke(new BasicStroke(Math.max(1f, ICE_WAKE_STROKE_CELLS * wake.unit()), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND, 1f, dash, 0f));
        float r = wake.radius();
        g2.draw(new Ellipse2D.Float(wake.centerX() - r, wake.centerY() - r, r * 2, r * 2));
        g2.setStroke(defaultStroke);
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

    void paintBeam(Graphics2D g2, BeamDraw beam) {
        Stroke defaultStroke = g2.getStroke();
        g2.setColor(ColorAlpha.scaleAlpha(EffectLooks.color(beam.look()), beam.alpha()));
        g2.setStroke(new BasicStroke(beam.strokeWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_BEVEL));
        g2.draw(new Line2D.Float(beam.fromX(), beam.fromY(), beam.toX(), beam.toY()));
        g2.setStroke(defaultStroke);
    }

    /** The streak in short pieces, each brighter, wider and nearer the head colour than the one behind it. */
    void paintTracer(Graphics2D g2, TracerDraw tracer) {
        Stroke defaultStroke = g2.getStroke();
        Color tail = EffectLooks.color(tracer.tail());
        Color head = EffectLooks.color(tracer.head());
        float dx = tracer.toX() - tracer.fromX();
        float dy = tracer.toY() - tracer.fromY();
        for (int i = 0; i < TRACER_PIECES; i++) {
            float share = i / (TRACER_PIECES - 1f);
            float a = (float) i / TRACER_PIECES;
            float b = (i + 1f) / TRACER_PIECES;
            g2.setColor(ColorAlpha.scaleAlpha(Hud.mix(tail, head, share),
                    tracer.alpha() * (TRACER_TAIL_ALPHA + (1f - TRACER_TAIL_ALPHA) * share)));
            g2.setStroke(new BasicStroke(tracer.strokeWidth() * (TRACER_TAIL_WIDTH + (1f - TRACER_TAIL_WIDTH) * share),
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_BEVEL));
            g2.draw(new Line2D.Float(tracer.fromX() + dx * a, tracer.fromY() + dy * a,
                    tracer.fromX() + dx * b, tracer.fromY() + dy * b));
        }
        g2.setStroke(defaultStroke);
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
