package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.FlatShapes;
import td.ui.paint.HandPen;
import td.ui.paint.SpellLooks;
import td.ui.paint.Stamps;
import td.ui.paint.Symbols;
import td.ui.paint.Tones;
import td.ui.render.AimDraw;
import td.ui.render.AimSignDraw;
import td.ui.render.SpellLook;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * The signs of the spell in hand, over everything the player reads, flat and facing the viewer with a crisp dark edge:
 * the lock on each unit it would take, a cross on one it may not, what comes and stands there as
 * the spell's own mark, the name of the unit aimed at, and the mark of the tower that would cast it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimSignArt {

    /** A sign's stroke in cells, and its least in device pixels. */
    private static final float STROKE = 0.05f;
    private static final float STROKE_LEAST = 1.6f;
    /** The dark edge round a sign's strokes, as wide again as a share of its stroke. */
    private static final float EDGE = 1.2f;
    /** A lock: how far each of its four arcs runs, in degrees, how far out it starts, and in how many steps it closes. */
    private static final double LOCK_ARC = 48;
    /** The arcs of a unit taken beside others: shorter, so none reads as the tower that casts. */
    private static final double TAKEN_ARC = 30;
    private static final float LOCK_OPEN = 0.7f;
    private static final int LOCK_STEPS = 8;
    /** The darts of a chosen unit's lock, pointing in through its gaps: their length and half their width in cells. */
    private static final double LOCK_DART = 0.15;
    private static final double LOCK_DART_WIDE = 0.065;
    private static final int STEPS_PER_CELL = 32;
    /** A cross's arms: where each starts out from its middle, as a share of its reach, and how far past a unit it runs. */
    private static final float CROSS_IN = 0.18f;
    private static final float CROSS_PAST = 1.15f;
    /** The casting tower's four arcs, in degrees, and how far its colour goes toward the hand's white. */
    private static final double CASTER_ARC = 64;
    private static final float CASTER_WHITE = 0.45f;
    private static final float LEADER_DOT = 0.035f;
    private static final float LEADER_GAP = 0.1f;
    private static final float EMBLEM_ALPHA = 0.7f;
    /** Its inside: thin, for enemies may stand behind it. */
    private static final float EMBLEM_FILL = 0.28f;
    /** Half the box a mark and its dark edge fit, in its size. */
    private static final double EMBLEM_REACH = 1.4;

    private record LockLook(AimInk ink, int radiusSteps, int openSteps, boolean chosen) {
    }

    private record EmblemLook(AimInk ink, int sizeSteps) {
    }

    private record CasterLook(SpellLook spell, int radiusSteps, int scale) {
    }

    private AimSignArt() {
    }

    static void paint(Graphics2D g2, AimSignDraw draw, int scale) {
        Stroke kept = g2.getStroke();
        for (AimDraw.Sign sign : draw.signs()) {
            switch (sign) {
                case AimDraw.Lock lock -> lock(g2, lock, draw.spell(), scale);
                case AimDraw.Cross cross -> cross(g2, cross.at(), scale);
                case AimDraw.Emblem emblem -> emblem(g2, emblem, draw.spell(), scale);
                case AimDraw.Leader leader -> leader(g2, leader.way(), scale);
                case AimDraw.Caster caster -> caster(g2, caster.tower(), draw.spell(), scale);
                case AimDraw.Label label -> AimLabelArt.paint(g2, label, draw.spell());
            }
        }
        g2.setStroke(kept);
    }

    /** Four arcs closing round the unit, the chosen one's with a dart in each gap; the body inside is left clear. */
    private static void lock(Graphics2D g2, AimDraw.Lock lock, SpellLook spell, int scale) {
        int steps = Math.max(1, Math.round(lock.unit().radius() / scale * STEPS_PER_CELL));
        int open = Math.round(lock.open() * LOCK_STEPS);
        float radius = (float) steps / STEPS_PER_CELL * scale * (1 + LOCK_OPEN * open / LOCK_STEPS);
        Stamps.paint(g2, new LockLook(new AimInk(spell, true, scale), steps, open, lock.chosen()), lock.unit().x(), lock.unit().y(),
                radius + scale * LOCK_DART, g -> {
                    double alpha = 1 - 0.6 * open / LOCK_STEPS;
                    Color ink = ColorAlpha.faded(lock.chosen() ? AimInk.WHITE
                            : Tones.toward(AimInk.hueOf(spell), AimInk.WHITE, CASTER_WHITE), alpha);
                    stroke(g, arcs(radius, lock.chosen() ? LOCK_ARC : TAKEN_ARC), ink, scale);
                    if (lock.chosen()) {
                        for (int i = 0; i < 4; i++) {
                            edged(g, dart(i * Math.PI / 2, radius, scale), ink, scale);
                        }
                    }
                });
    }

    private static Shape dart(double angle, float radius, int scale) {
        double dx = Math.cos(angle);
        double dy = Math.sin(angle);
        double out = radius + scale * LOCK_DART / 4;
        double tip = out - scale * LOCK_DART;
        double wide = scale * LOCK_DART_WIDE;
        return FlatShapes.polygon(new double[] {dx * tip, dy * tip}, new double[] {dx * out - dy * wide, dy * out + dx * wide},
                new double[] {dx * out + dy * wide, dy * out - dx * wide});
    }

    /** Four arcs of a ring round the origin, each {@code degrees} long, with their gaps up, down and to the sides. */
    private static Shape arcs(float radius, double degrees) {
        Path2D.Double arcs = new Path2D.Double();
        for (int i = 0; i < 4; i++) {
            arcs.append(new Arc2D.Double(-radius, -radius, 2 * radius, 2 * radius, 45 + 90 * i - degrees / 2, degrees,
                    Arc2D.OPEN), false);
        }
        return arcs;
    }

    /**
     * "This casts nothing": an X, its arms from a middle left open just enough that what it was aimed at shows through;
     * never four short arms pointing in, which a sight has.
     */
    private static void cross(Graphics2D g2, AimDraw.Circle at, int scale) {
        float out = at.radius() * CROSS_PAST;
        float in = out * CROSS_IN;
        Path2D.Float arms = new Path2D.Float();
        for (int quarter = 0; quarter < 4; quarter++) {
            double angle = Math.PI / 4 + quarter * Math.PI / 2;
            float dx = (float) Math.cos(angle);
            float dy = (float) Math.sin(angle);
            arms.moveTo(at.x() + dx * in, at.y() + dy * in);
            arms.lineTo(at.x() + dx * out, at.y() + dy * out);
        }
        stroke(g2, arms, AimInk.BLOCKED, scale);
    }

    /** The spell's own mark where what it sends comes from or would stand: see-through, for it is not there yet. */
    private static void emblem(Graphics2D g2, AimDraw.Emblem emblem, SpellLook spell, int scale) {
        AimInk ink = new AimInk(spell, true, scale);
        int steps = ink.steps(emblem.size());
        double reach = emblem.size() * EMBLEM_REACH;
        Stamps.paintTurned(g2, new EmblemLook(ink, steps), emblem.x(), emblem.y(), emblem.turn(), -reach, -reach, reach,
                reach, g -> drawEmblem(g, ink.pixels(steps), spell, scale));
    }

    private static void drawEmblem(Graphics2D g2, float size, SpellLook spell, int scale) {
        Shape mark = AffineTransform.getScaleInstance(size, size).createTransformedShape(SpellLooks.mark(spell));
        float width = width(g2, scale);
        g2.setStroke(new BasicStroke(width * (1 + EDGE), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.faded(Symbols.EDGE, EMBLEM_ALPHA));
        g2.draw(mark);
        Color ink = Tones.toward(AimInk.hueOf(spell), AimInk.WHITE, 0.6f);
        g2.setColor(ColorAlpha.faded(ink, EMBLEM_FILL));
        g2.fill(mark);
        g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ink);
        g2.draw(mark);
    }

    private static void leader(Graphics2D g2, AimDraw.Way way, int scale) {
        g2.setStroke(new BasicStroke(scale * LEADER_DOT, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                new float[] {0f, scale * LEADER_GAP}, 0f));
        g2.setColor(AimInk.WHITE);
        g2.draw(new Line2D.Float(way.fromX(), way.fromY(), way.toX(), way.toY()));
    }

    /**
     * The tower that would cast: four long arcs round its footing in the spell's colour, never red: the tower is not
     * what is wrong, and red arcs round it would make a target of it.
     */
    private static void caster(Graphics2D g2, AimDraw.Circle tower, SpellLook spell, int scale) {
        int steps = Math.max(1, Math.round(tower.radius() / scale * STEPS_PER_CELL));
        float radius = (float) steps / STEPS_PER_CELL * scale;
        Stamps.paint(g2, new CasterLook(spell, steps, scale), tower.x(), tower.y(), radius + scale * 2 * STROKE,
                g -> stroke(g, arcs(radius, CASTER_ARC), Tones.toward(AimInk.hueOf(spell), AimInk.WHITE, CASTER_WHITE),
                        scale));
    }

    static float width(Graphics2D g2, int scale) {
        return (float) Math.max(STROKE_LEAST / HandPen.device(g2), scale * STROKE);
    }

    /** {@code shape} filled with {@code ink} inside a crisp dark edge, so it reads over fire and bodies alike. */
    static void edged(Graphics2D g2, Shape shape, Color ink, int scale) {
        g2.setStroke(new BasicStroke(width(g2, scale) * EDGE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(Symbols.EDGE, ink.getAlpha()));
        g2.draw(shape);
        g2.setColor(ink);
        g2.fill(shape);
    }

    /** {@code shape} in {@code ink} over a crisp dark edge, as a sign on the board is. */
    static void stroke(Graphics2D g2, Shape shape, Color ink, int scale) {
        float width = width(g2, scale);
        g2.setStroke(new BasicStroke(width * (1 + EDGE), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(Symbols.EDGE, ink.getAlpha()));
        g2.draw(shape);
        g2.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ink);
        g2.draw(shape);
    }
}
