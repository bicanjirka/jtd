package td.ui.tower;

import td.ui.enemy.EnemySprites;
import td.ui.paint.Easing;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.ShockDraw;
import td.ui.render.SpellBlastDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;

/** Where a spell lands: the Stormcaller's shock on an enemy, and either fork's blast. */
final class SpellBlastArt {

    private static final Color SHOCK_RIM = new Color(0x78c8ff);
    private static final Color BONE = new Color(0xeef6ff);

    /** A shock flickers between black and lit this many times over its length. */
    private static final int SHOCK_FLICKERS = 4;
    /**
     * A shock's glow and its arcs, in body radii: the arcs crawl along its outline, standing off it only a little, so a
     * shock stays on the enemy it hit and leaves its neighbours in a crowd alone.
     */
    private static final double SHOCK_GLOW_RADII = 1.6;
    private static final double SHOCK_GLOW_ALPHA = 0.45;
    private static final int SHOCK_ARCS = 3;
    private static final double SHOCK_ARC_SPAN = 1.0 / 6;
    private static final double SHOCK_ARC_LIFT_RADII = 0.15;
    private static final double SHOCK_ARC_SWING_RADII = 0.14;

    /** A spell's blast: its inner ring runs out over this share of it, its outer one starts here. */
    private static final double INNER_RING_SHARE = 0.45;
    private static final double OUTER_RING_START = 0.3;
    /** The Stormcaller's arcs leap out over this share of its blast. */
    private static final double ARC_SHARE = 0.35;
    private static final int STORM_ARCS = 4;
    /** The Hexer's star: each line is drawn over this share of its blast and fades over the next, a frame or two. */
    private static final int PENTAGRAM_LINES = 5;
    private static final double PENTAGRAM_LINE_SHARE = 0.13;
    private static final double PENTAGRAM_LINE_LINGER = 0.08;
    private SpellBlastArt() {
    }

    // ---- the shock -------------------------------------------------------------------------------------------------

    /**
     * An enemy shocked as in a cartoon: it flickers black inside an electric rim, arcs crawling along it, and with
     * {@code skeleton} its bones show through.
     */
    static void shock(Graphics2D g2, ShockDraw shock) {
        EnemyBodyDraw body = shock.body();
        double p = shock.progress();
        double alpha = (1 - body.cloakProgress()) * (p < 0.7 ? 1 : 1 - (p - 0.7) / 0.3);
        if (alpha <= 0) {
            return;
        }
        boolean dark = ((int) Math.floor(p * SHOCK_FLICKERS * 2)) % 2 == 0;
        Area silhouette = new Area(EnemySprites.silhouette(body));
        Rectangle2D bounds = silhouette.getBounds2D();
        double radius = body.scale();
        TowerLifeArt.glow(g2, bounds.getCenterX(), bounds.getCenterY(), radius * SHOCK_GLOW_RADII, SpellArt.STORM_GLOW,
                SHOCK_GLOW_ALPHA * alpha);
        g2.setColor(TowerLifeArt.faded(SpellArt.SHOCK_BLACK, (dark ? 0.95 : 0.55) * alpha));
        g2.fill(silhouette);
        if (shock.skeleton()) {
            Shape clip = g2.getClip();
            g2.clip(silhouette);
            g2.setColor(TowerLifeArt.faded(BONE, (dark ? 1 : 0.6) * alpha));
            g2.fill(EnemySprites.skeleton(body));
            g2.setClip(clip);
        }
        Stroke stroke = g2.getStroke();
        double rim = Math.max(1, body.scale() * 0.14);
        g2.setStroke(new BasicStroke((float) (rim * 2.2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(SHOCK_RIM, 0.55 * alpha));
        g2.draw(silhouette);
        g2.setStroke(new BasicStroke((float) rim, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(dark ? Color.WHITE : SHOCK_RIM, alpha));
        g2.draw(silhouette);
        int frame = (int) Math.floor(p * SHOCK_FLICKERS * 4);
        g2.setStroke(new BasicStroke((float) Math.max(0.7, rim * 0.6), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double[] corners = corners(silhouette);
        int count = corners.length / 2;
        if (count > 1) {
            double cx = bounds.getCenterX();
            double cy = bounds.getCenterY();
            for (int k = 0; k < SHOCK_ARCS; k++) {
                int from = (int) (ParticleArt.hash(shock.seed() + frame, k) * count);
                int to = (from + Math.max(1, (int) (count * SHOCK_ARC_SPAN))) % count;
                double lift = radius * SHOCK_ARC_LIFT_RADII;
                double[] start = outward(corners, from, cx, cy, lift);
                double[] end = outward(corners, to, cx, cy, lift * 1.5);
                g2.setColor(TowerLifeArt.faded(k == 0 ? Color.WHITE : SHOCK_RIM, 0.9 * alpha));
                g2.draw(SpellArt.zigzag(start[0], start[1], end[0], end[1], 3, radius * SHOCK_ARC_SWING_RADII,
                        shock.seed() * 7 + frame * 13 + k));
            }
        }
        g2.setStroke(stroke);
    }

    /** The corners of {@code outline}, as x, y pairs. */
    private static double[] corners(Shape outline) {
        double[] corners = new double[64];
        int size = 0;
        double[] point = new double[6];
        for (PathIterator path = outline.getPathIterator(null); !path.isDone(); path.next()) {
            int segment = path.currentSegment(point);
            if (segment == PathIterator.SEG_MOVETO || segment == PathIterator.SEG_LINETO) {
                if (size + 2 > corners.length) {
                    corners = Arrays.copyOf(corners, corners.length * 2);
                }
                corners[size++] = point[0];
                corners[size++] = point[1];
            }
        }
        return Arrays.copyOf(corners, size);
    }

    /** The {@code index}th corner, pushed {@code by} further from {@code cx, cy}. */
    private static double[] outward(double[] corners, int index, double cx, double cy, double by) {
        double x = corners[index * 2];
        double y = corners[index * 2 + 1];
        double distance = Math.max(1e-6, Math.hypot(x - cx, y - cy));
        return new double[] {x + (x - cx) / distance * by, y + (y - cy) / distance * by};
    }

    // ---- blasts ----------------------------------------------------------------------------------------------------

    /** A spellcasting Burst's blast, marking where its full damage ends and where its edge does. */
    static void blast(Graphics2D g2, SpellBlastDraw blast) {
        switch (blast.look()) {
            case STORM -> stormBlast(g2, blast);
            case HEX -> hexBlast(g2, blast);
        }
    }

    /**
     * The inner ring of a spell's blast, running out to the core early in it and fading as it gets there, then the
     * outer one, running from the core to the edge; a blast with no edge share shows only the inner. Each is handed to
     * {@code ring} with its radius and strength while it shows.
     */
    private static void blastRings(SpellBlastDraw blast, RingPainter ring) {
        double p = blast.progress();
        double inner = Easing.clamp01(p / INNER_RING_SHARE);
        if (inner < 1) {
            ring.paint(blast.core() * Easing.outStrong(inner), 1 - inner);
        }
        double outer = Easing.clamp01((p - OUTER_RING_START) / (1 - OUTER_RING_START));
        if (blast.edge() > blast.core() && outer > 0 && outer < 1) {
            ring.paint(blast.core() + (blast.edge() - blast.core()) * Easing.outStrong(outer), 1 - outer);
        }
    }

    @FunctionalInterface
    private interface RingPainter {
        void paint(double radius, double strength);
    }

    /** A brief flash where a spell lands. */
    private static void blastFlash(Graphics2D g2, SpellBlastDraw blast, Color color) {
        double p = blast.progress();
        if (p < SpellArt.FLASH_SHARE) {
            TowerLifeArt.glow(g2, blast.x(), blast.y(), blast.core() * 0.9, color, 0.7 * (1 - p / SpellArt.FLASH_SHARE));
        }
    }

    /**
     * An electric blast: a flash, a few arcs of lightning leaping out of the landing, and crackling rings running out to
     * the core and then the edge, their crackle changing every few frames.
     */
    private static void stormBlast(Graphics2D g2, SpellBlastDraw blast) {
        double p = blast.progress();
        double x = blast.x();
        double y = blast.y();
        double cell = blast.scale();
        int frame = blast.seed() * 17 + (int) Math.floor(p * 10);
        blastFlash(g2, blast, Color.WHITE);
        Stroke stroke = g2.getStroke();
        blastRings(blast, (r, strength) -> {
            Shape ring = jaggedRing(x, y, r, cell * 0.04, frame);
            SpellArt.stroke(g2, ring, cell * 0.1, SpellArt.STORM_GLOW, 0.35 * strength);
            SpellArt.stroke(g2, ring, cell * 0.03, Color.WHITE, 0.85 * strength);
        });
        double arcs = p / ARC_SHARE;
        if (arcs < 1) {
            double reach = blast.core() * (0.4 + 0.6 * Easing.outStrong(arcs));
            for (int k = 0; k < STORM_ARCS; k++) {
                double a = (k + ParticleArt.hash(frame, k)) * 2 * Math.PI / STORM_ARCS;
                Shape arc = SpellArt.zigzag(x, y, x + Math.cos(a) * reach, y + Math.sin(a) * reach, 2, reach * 0.2, frame + k);
                SpellArt.stroke(g2, arc, cell * 0.08, SpellArt.STORM_GLOW, 0.4 * (1 - arcs));
                SpellArt.stroke(g2, arc, cell * 0.03, Color.WHITE, 1 - arcs);
            }
        }
        g2.setStroke(stroke);
    }

    /**
     * A briefly summoned pentagram: a flash, its star drawn line by line, each line fading a moment after the next
     * starts, and rings running out to the core and then the edge.
     */
    private static void hexBlast(Graphics2D g2, SpellBlastDraw blast) {
        double p = blast.progress();
        double x = blast.x();
        double y = blast.y();
        double cell = blast.scale();
        blastFlash(g2, blast, SpellArt.ARCANE_HOT);
        Stroke stroke = g2.getStroke();
        blastRings(blast, (r, strength) -> {
            Shape ring = new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
            SpellArt.stroke(g2, ring, cell * 0.1, SpellArt.ARCANE_GLOW, 0.35 * strength);
            SpellArt.stroke(g2, ring, cell * 0.03, SpellArt.ARCANE_HOT, 0.85 * strength);
        });
        double turn = ParticleArt.hash(blast.seed(), 0) * 2 * Math.PI;
        double r = blast.core() * 0.85;
        for (int i = 0; i < PENTAGRAM_LINES; i++) {
            double start = i * PENTAGRAM_LINE_SHARE;
            double drawn = Easing.clamp01((p - start) / PENTAGRAM_LINE_SHARE);
            double gone = (p - start - PENTAGRAM_LINE_SHARE) / PENTAGRAM_LINE_LINGER;
            if (drawn <= 0 || gone >= 1) {
                continue;
            }
            double a = turn + i * 4 * Math.PI / 5;
            double b = turn + (i + 1) * 4 * Math.PI / 5;
            double fromX = x + Math.cos(a) * r;
            double fromY = y + Math.sin(a) * r;
            double toX = fromX + (x + Math.cos(b) * r - fromX) * drawn;
            double toY = fromY + (y + Math.sin(b) * r - fromY) * drawn;
            Shape line = new Line2D.Double(fromX, fromY, toX, toY);
            double strength = 1 - Easing.clamp01(gone);
            SpellArt.stroke(g2, line, cell * 0.12, SpellArt.ARCANE_GLOW, 0.45 * strength);
            SpellArt.stroke(g2, line, cell * 0.04, SpellArt.ARCANE_HOT, strength);
        }
        g2.setStroke(stroke);
    }

    /** A circle of {@code r} round {@code x, y} whose points swing in and out by up to {@code jitter}. */
    private static Path2D.Double jaggedRing(double x, double y, double r, double jitter, int seed) {
        int points = Math.max(16, (int) Math.ceil(r * 1.2));
        Path2D.Double ring = new Path2D.Double();
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            double rr = r + (ParticleArt.hash(seed, i) - 0.5) * 2 * jitter;
            if (i == 0) {
                ring.moveTo(x + Math.cos(a) * rr, y + Math.sin(a) * rr);
            } else {
                ring.lineTo(x + Math.cos(a) * rr, y + Math.sin(a) * rr);
            }
        }
        ring.closePath();
        return ring;
    }
}
