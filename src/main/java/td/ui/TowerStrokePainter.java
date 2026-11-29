package td.ui;

import td.ui.render.BeamDraw;
import td.ui.render.IceWakeDraw;
import td.ui.render.Palette;
import td.ui.render.RingDraw;
import td.ui.render.StreamDraw;
import td.ui.render.TowerStatusDraw;
import td.ui.render.TracerDraw;
import td.ui.render.WardOutlineDraw;
import td.ui.render.ZoneArcDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/** Paints the tower effects that are plain strokes and fills: beams, tracers, flame streams, rings and status marks. */
final class TowerStrokePainter {

    /** A tracer is drawn in this many pieces; its back end at this share of the opacity and width of its head. */
    private static final int TRACER_PIECES = 6;
    private static final float TRACER_TAIL_ALPHA = 0.25f;
    private static final float TRACER_TAIL_WIDTH = 0.65f;
    private static final float WARD_STROKE_CELLS = 0.03f;
    private static final float[] WARD_DASH_CELLS = {0.16f, 0.05f, 0.03f, 0.05f};
    /** An Ice Wake's frost ring: faint, thin and broken into short dashes, in cells. */
    private static final int ICE_WAKE_ALPHA = 120;
    private static final float ICE_WAKE_STROKE_CELLS = 0.035f;
    private static final float[] ICE_WAKE_DASH_CELLS = {0.08f, 0.07f};
    /** How wide a tongue's root at the muzzle is, as a share of its reach. */
    private static final float STREAM_ROOT_SHARE = 0.01f;
    /** How much shorter a tongue is at its sides than along its middle. */
    private static final float STREAM_SIDE_FALL = 0.10f;
    /** How far a tongue's notches and tips reach, and by how much more at most, as shares of its reach. */
    private static final float STREAM_NOTCH_REACH = 0.78f;
    private static final float STREAM_NOTCH_SPREAD = 0.10f;
    private static final float STREAM_TIP_REACH = 0.96f;
    private static final float STREAM_TIP_SPREAD = 0.08f;
    /** Seeds a flicker step leaves to its tongues, so no two tongues of one stream share their tips. */
    private static final int STREAM_TONGUE_SEEDS = 7;

    /** Each tongue of the stream, the outermost first, turned to its heading at the muzzle. */
    void paintStream(Graphics2D g2, StreamDraw stream) {
        AffineTransform save = g2.getTransform();
        g2.translate(stream.originX(), stream.originY());
        g2.rotate(stream.headingRadians());
        for (int i = 0; i < stream.tongues().size(); i++) {
            StreamDraw.Tongue tongue = stream.tongues().get(i);
            g2.setColor(ColorAlpha.withAlpha(Java2DFrameRenderer.colorFor(tongue.palette()), Math.round(tongue.alpha() * 255)));
            g2.fill(tongue(tongue, stream.flicker() * STREAM_TONGUE_SEEDS + i));
        }
        g2.setTransform(save);
    }

    /**
     * A tongue along +x from the muzzle: its edge runs through tips and notches across its width, a little shorter
     * toward its sides, each point's reach drawn from {@code seed}.
     */
    private static Shape tongue(StreamDraw.Tongue tongue, int seed) {
        Path2D.Float path = new Path2D.Float();
        float half = tongue.halfWidthRadians();
        float root = tongue.reach() * STREAM_ROOT_SHARE;
        path.moveTo(0, root);
        path.lineTo(0, -root);
        int points = tongue.tips() * 2;
        for (int i = 0; i <= points; i++) {
            float angle = -half + 2 * half * i / points;
            float edge = 1f - STREAM_SIDE_FALL * Math.abs(angle / half);
            float roll = jitter(seed, i);
            float share = i % 2 == 0 ? STREAM_NOTCH_REACH + STREAM_NOTCH_SPREAD * roll
                    : STREAM_TIP_REACH + STREAM_TIP_SPREAD * roll;
            float r = tongue.reach() * edge * share;
            path.lineTo(Math.cos(angle) * r, Math.sin(angle) * r);
        }
        path.closePath();
        return path;
    }

    /** A value in [0, 1) from {@code seed} and {@code index}, the same every time they are. */
    private static float jitter(int seed, int index) {
        int h = seed * 0x9E3779B1 + index * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFF) / 65536f;
    }

    /** The Ward's thin dashed rune line in Silence's colour, round every warded field at once. */
    void paintWardOutline(Graphics2D g2, WardOutlineDraw ward) {
        float[] dash = new float[WARD_DASH_CELLS.length];
        for (int i = 0; i < dash.length; i++) {
            dash[i] = WARD_DASH_CELLS[i] * ward.unit();
        }
        Stroke defaultStroke = g2.getStroke();
        g2.setColor(Java2DFrameRenderer.colorFor(Palette.STATUS_MARKER_SILENCED));
        g2.setStroke(new BasicStroke(Math.max(1f, WARD_STROKE_CELLS * ward.unit()), BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_ROUND, 1f, dash, 0f));
        Path2D edge = new Path2D.Float(Path2D.WIND_NON_ZERO);
        for (ZoneArcDraw arc : ward.edge()) {
            float r = arc.radius();
            edge.append(new Arc2D.Float(arc.centerX() - r, arc.centerY() - r, r * 2, r * 2,
                    (float) -Math.toDegrees(arc.startRadians()), (float) -Math.toDegrees(arc.sweepRadians()), Arc2D.OPEN), false);
        }
        g2.draw(edge);
        g2.setStroke(defaultStroke);
    }

    void paintIceWake(Graphics2D g2, IceWakeDraw wake) {
        float[] dash = new float[ICE_WAKE_DASH_CELLS.length];
        for (int i = 0; i < dash.length; i++) {
            dash[i] = ICE_WAKE_DASH_CELLS[i] * wake.unit();
        }
        Stroke defaultStroke = g2.getStroke();
        g2.setColor(ColorAlpha.withAlpha(Java2DFrameRenderer.colorFor(Palette.PROJECTILE_FROST), ICE_WAKE_ALPHA));
        g2.setStroke(new BasicStroke(Math.max(1f, ICE_WAKE_STROKE_CELLS * wake.unit()), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND, 1f, dash, 0f));
        float r = wake.radius();
        g2.draw(new Ellipse2D.Float(wake.centerX() - r, wake.centerY() - r, r * 2, r * 2));
        g2.setStroke(defaultStroke);
    }

    void paintRing(Graphics2D g2, RingDraw ring) {
        if (ring.radius() <= 0) {
            return;
        }
        SoftLine.paint(g2, new Ellipse2D.Float(ring.centerX() - ring.radius(), ring.centerY() - ring.radius(),
                ring.radius() * 2, ring.radius() * 2),
                ColorAlpha.withAlpha(Java2DFrameRenderer.colorFor(ring.palette()), Math.round(ring.alpha() * 255)));
    }

    void paintBeam(Graphics2D g2, BeamDraw beam) {
        Stroke defaultStroke = g2.getStroke();
        g2.setColor(ColorAlpha.scaleAlpha(Java2DFrameRenderer.colorFor(beam.palette()), beam.alpha()));
        g2.setStroke(new BasicStroke(beam.strokeWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_BEVEL));
        g2.draw(new Line2D.Float(beam.fromX(), beam.fromY(), beam.toX(), beam.toY()));
        g2.setStroke(defaultStroke);
    }

    /** The streak in short pieces, each brighter, wider and nearer the head colour than the one behind it. */
    void paintTracer(Graphics2D g2, TracerDraw tracer) {
        Stroke defaultStroke = g2.getStroke();
        Color tail = Java2DFrameRenderer.colorFor(tracer.tail());
        Color head = Java2DFrameRenderer.colorFor(tracer.head());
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
        g2.setColor(Java2DFrameRenderer.colorFor(status.palette()));
        g2.fill(Java2DFrameRenderer.diamondShape(status.scale()));
        g2.setTransform(save);
    }
}
