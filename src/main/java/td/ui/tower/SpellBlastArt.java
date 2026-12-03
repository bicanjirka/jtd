package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.enemy.EnemySprites;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.ShockDraw;
import td.ui.render.SpellBlastDraw;
import td.ui.render.StandingMotif;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;

/** Where a Burst's shot lands: a stone's crack, either fork's blast, and the Stormcaller's shock on an enemy. */
final class SpellBlastArt {

    /** A shock flickers between black and lit this many times over its length. */
    private static final int SHOCK_FLICKERS = 4;
    /** The shock's rim and arcs, in cells and body radii: the arcs crawl along the outline, standing off it a little. */
    private static final double SHOCK_RIM_CELLS = 0.025;
    private static final double SHOCK_ARC_CELLS = 0.015;
    private static final int SHOCK_ARCS = 3;
    private static final double SHOCK_ARC_SPAN = 1.0 / 6;
    private static final double SHOCK_ARC_LIFT_RADII = 0.15;
    private static final double SHOCK_ARC_SWING_RADII = 0.14;
    /** The shock's arcs crawl over this share of it, its body stays dark until this share, then lightens. */
    private static final double SHOCK_ARCS_END = 0.6;
    private static final double SHOCK_DARK_END = 0.7;

    /** A spell's blast: its inner ring runs out over this share of it, its outer one starts here. */
    private static final double INNER_RING_SHARE = 0.45;
    private static final double OUTER_RING_START = 0.3;
    private static final double FLASH_CELLS = 0.18;
    private static final double FLASH_HEIGHT = 0.15;
    /** The storm's forks leap out over this share of its blast. */
    private static final double FORK_SHARE = 0.6;
    private static final int STORM_FORKS = 4;
    /** The forks are kept in this many sets of shapes; a fork swings this share of its reach, under a glow this wide. */
    private static final int FORK_SHAPES = 4;
    private static final double FORK_SWING = 0.15;
    private static final double FORK_GLOW_CELLS = 0.06;
    private static final double FORK_GLOW_ALPHA = 0.45;
    /** A crackling ring is kept in this many shapes of its crackle, which it changes this many times over its blast. */
    private static final int CRACKLES = 4;
    private static final int CRACKLE_CHANGES = 10;
    private static final int RING_STEPS_PER_CELL = 16;
    private static final int HEX_MOTES = 5;
    private static final int STONE_CHIPS = 4;
    private static final int LAST_TONE = EffectLooks.TONE_STEPS - 1;
    private static final Color HEX_RING = BeingPainter.mix(EffectLooks.color(EffectLook.HEXER_DETONATION), Color.WHITE,
            0.3);
    private static final Color STORM_LINE = BeingPainter.mix(EffectLooks.color(EffectLook.STORM_BLAST), Color.WHITE,
            0.6);

    private SpellBlastArt() {
    }

    // ---- the shock -------------------------------------------------------------------------------------------------

    /**
     * An enemy shocked as in a cartoon: its body gone dark inside a lit rim, flickering, arcs crawling along it, and with
     * {@code skeleton} its bones showing pale through it.
     */
    static void shock(Graphics2D g2, ShockDraw shock, int scale) {
        EnemyBodyDraw body = shock.body();
        double p = shock.progress();
        double flicker = ((int) Math.floor(p * SHOCK_FLICKERS * 2)) % 2 == 0 ? 1 : 0.6;
        double dark = (1 - body.cloakProgress())
                * (p < SHOCK_DARK_END ? flicker : 1 - (p - SHOCK_DARK_END) / (1 - SHOCK_DARK_END));
        if (dark <= 0) {
            return;
        }
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, dark)));
        Stamps.paint(g2, new ShockLook(EnemySprites.pictureId(body), shock.skeleton(), scale), body.x(), body.y(),
                () -> roomRound(body, scale), g -> {
                    g.translate(-body.x(), -body.y());
                    darkened(g, body, EnemySprites.silhouette(body), shock.skeleton(), scale);
                });
        g2.setComposite(composite);
        if (p < SHOCK_ARCS_END) {
            Stroke stroke = g2.getStroke();
            arcs(g2, shock, EnemySprites.silhouette(body), scale, 1 - p / SHOCK_ARCS_END);
            g2.setStroke(stroke);
        }
    }

    /** The box round {@code body}'s outline and its rim, from its own place. */
    private static Rectangle2D roomRound(EnemyBodyDraw body, int scale) {
        Rectangle2D bounds = EnemySprites.silhouette(body).getBounds2D();
        double room = scale * SHOCK_RIM_CELLS;
        return new Rectangle2D.Double(bounds.getMinX() - body.x() - room, bounds.getMinY() - body.y() - room,
                bounds.getWidth() + 2 * room, bounds.getHeight() + 2 * room);
    }

    /** What names a kept shocked body: the picture it darkens, whether its bones show, and a cell's pixels. */
    private record ShockLook(long picture, boolean skeleton, int scale) {
    }

    /**
     * The body gone dark inside its lit rim, at its full strength: kept as a picture per body picture, since the rim
     * stroked round every shocked enemy every frame cost more than all else a storm draws.
     */
    private static void darkened(Graphics2D g2, EnemyBodyDraw body, Shape outline, boolean skeleton, int scale) {
        g2.setColor(TowerLifeArt.faded(EffectLooks.color(EffectLook.SHOCK_DARK), 0.85));
        g2.fill(outline);
        if (skeleton) {
            g2.setColor(EffectLooks.color(EffectLook.SHOCK_BONE));
            g2.fill(EnemySprites.skeleton(body));
        }
        SpellArt.stroke(g2, outline, scale * SHOCK_RIM_CELLS, EffectLooks.color(EffectLook.SHOCK_RIM), 0.8);
    }

    /** Arcs crawling along {@code outline}, each from one of its corners to one a little further round. */
    private static void arcs(Graphics2D g2, ShockDraw shock, Shape outline, int scale, double alpha) {
        double[] corners = corners(outline);
        int count = corners.length / 2;
        if (count < 2) {
            return;
        }
        Rectangle2D bounds = outline.getBounds2D();
        double radius = shock.body().scale();
        int frame = (int) Math.floor(shock.progress() * SHOCK_FLICKERS * 4);
        Color arc = EffectLooks.color(EffectLook.STORM_BLAST);
        for (int k = 0; k < SHOCK_ARCS; k++) {
            int from = (int) (ParticleArt.hash(shock.seed() + frame, k) * count);
            int to = (from + Math.max(1, (int) (count * SHOCK_ARC_SPAN))) % count;
            double lift = radius * SHOCK_ARC_LIFT_RADII;
            double[] start = outward(corners, from, bounds.getCenterX(), bounds.getCenterY(), lift);
            double[] end = outward(corners, to, bounds.getCenterX(), bounds.getCenterY(), lift * 1.5);
            SpellArt.stroke(g2, SpellArt.zigzag(start[0], start[1], end[0], end[1], 3, radius * SHOCK_ARC_SWING_RADII,
                    shock.seed() * 7 + frame * 13 + k), scale * SHOCK_ARC_CELLS, k == 0 ? Color.WHITE : arc, alpha);
        }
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

    /** A Burst's blast, marking where its full damage ends and where its edge does. */
    static void blast(Graphics2D g2, SpellBlastDraw blast, SceneLight light) {
        ImpactSite site = new ImpactSite(g2, blast.x(), blast.y(), blast.scale(), light);
        switch (blast.look()) {
            case STONE -> stone(site, blast);
            case STORM -> stormBlast(site, blast);
            case HEX -> hexBlast(site, blast);
        }
    }

    /** A stone cracking into chunks that bounce out, a puff of dust, and a hairline ring for its reach. */
    private static void stone(ImpactSite site, SpellBlastDraw blast) {
        double p = blast.progress();
        double o = Easing.out(p);
        double fade = 1 - p;
        site.ring(blast.edge() * ImpactSite.stepped(0.6 + 0.4 * o), EffectLook.STONE_RING, 0.7 * fade);
        site.stand(StandingMotif.PUFF, EffectLook.STONE, LAST_TONE, 0, 0, 0.02 + 0.1 * o, 0.12 + 0.12 * o, 0.7 * fade, 0);
        double d = 0.06 + 0.4 * o;
        double z = Math.abs(Math.sin(o * Math.PI * 1.6)) * 0.22 * (1 - o) + 0.03;
        for (int i = 0; i < STONE_CHIPS; i++) {
            double a = i * 1.7 + 0.4 + blast.seed();
            site.stand(StandingMotif.CHIP, EffectLook.STONE, LAST_TONE, Math.cos(a) * d, Math.sin(a) * d * 0.6, z,
                    0.035 - 0.004 * i, Math.min(1, 4 * fade), 0);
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
            ring.paint(blast.core() * ImpactSite.stepped(Easing.out(inner)), 1 - inner * inner);
        }
        double outer = Easing.clamp01((p - OUTER_RING_START) / (1 - OUTER_RING_START));
        if (blast.edge() > blast.core() && outer > 0 && outer < 1) {
            ring.paint(blast.core() + (blast.edge() - blast.core()) * ImpactSite.stepped(Easing.out(outer)),
                    0.8 * (1 - outer));
        }
    }

    @FunctionalInterface
    private interface RingPainter {
        void paint(double radius, double strength);
    }

    /**
     * A storm's blast: its glow on the ground, a white flash shape with a few short forks leaping out of it, and
     * crackling rings running out to the core and then the edge.
     */
    private static void stormBlast(ImpactSite site, SpellBlastDraw blast) {
        double p = blast.progress();
        double fade = 1 - p;
        site.scorch(blast.edge() * 0.8, EffectLook.STORM_BLAST, 0.4 * fade);
        int crackle = Math.floorMod(blast.seed() + (int) Math.floor(p * CRACKLE_CHANGES), CRACKLES);
        blastRings(blast, (r, strength) -> crackling(site, r, crackle, strength));
        if (p < FORK_SHARE) {
            double a = 1 - p / FORK_SHARE;
            forks(site, blast, a);
            site.stand(StandingMotif.FLASH, EffectLook.STORM_BLAST, 0, 0, 0, FLASH_HEIGHT, FLASH_CELLS, a, 0);
        }
    }

    /** What names a kept set of forks: how far the blast reaches, which change of its crackle, and which shapes. */
    private record ForkLook(int edgeSteps, int change, int shape, int scale) {
    }

    /**
     * The storm's forks, leaping further with each change of its crackle: kept as a picture per change and shape, since
     * they change shape only then and stroking them live for every blast was a tenth of a storm's paint. The white
     * core lies over its glow, so they fade by the core's strength.
     */
    private static void forks(ImpactSite site, SpellBlastDraw blast, double alpha) {
        int scale = Math.max(1, (int) Math.round(site.cell()));
        int edgeSteps = (int) Math.round(blast.edge() / site.cell() * RING_STEPS_PER_CELL);
        int change = (int) Math.floor(blast.progress() * CRACKLE_CHANGES);
        int shape = Math.floorMod(blast.seed() * 17 + change, FORK_SHAPES);
        double reach = (double) edgeSteps / RING_STEPS_PER_CELL * scale
                * (0.35 + 0.35 * Easing.out((change + 0.5) / CRACKLE_CHANGES));
        if (reach <= 0) {
            return;
        }
        double lift = BeingPainter.LIFT * FLASH_HEIGHT * scale;
        double across = reach * (1 + FORK_SWING) + scale * FORK_GLOW_CELLS;
        double down = reach * (0.6 + FORK_SWING) + scale * FORK_GLOW_CELLS;
        Graphics2D g2 = site.graphics();
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                (float) Math.clamp(1 - (1 - alpha) * (1 - FORK_GLOW_ALPHA * alpha), 0, 1)));
        Stamps.paint(g2, new ForkLook(edgeSteps, change, shape, scale), (float) site.x(), (float) site.y(), -across,
                -Math.max(down, lift + reach * FORK_SWING + scale * FORK_GLOW_CELLS), across, down, g -> {
                    for (int i = 0; i < STORM_FORKS; i++) {
                        double angle = i * Math.PI / 2 + 0.5;
                        Shape fork = SpellArt.zigzag(0, -lift, Math.cos(angle) * reach, Math.sin(angle) * reach * 0.6, 3,
                                reach * FORK_SWING, (shape * CRACKLE_CHANGES + change) * STORM_FORKS + i);
                        SpellArt.stroke(g, fork, scale * FORK_GLOW_CELLS, EffectLooks.color(EffectLook.STORM_BLAST),
                                FORK_GLOW_ALPHA);
                        SpellArt.stroke(g, fork, scale * 0.02, Color.WHITE, 1);
                    }
                });
        g2.setComposite(composite);
    }

    private record CrackleLook(int radiusSteps, int crackle, int scale) {
    }

    /** A ring that crackles, kept as a picture per radius step and shape of its crackle. */
    private static void crackling(ImpactSite site, double radius, int crackle, double strength) {
        double cell = site.cell();
        int scale = Math.max(1, (int) Math.round(cell));
        int steps = (int) Math.round(radius / cell * RING_STEPS_PER_CELL);
        if (steps <= 0 || strength <= 0) {
            return;
        }
        float r = (float) steps / RING_STEPS_PER_CELL * scale;
        Graphics2D g2 = site.graphics();
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.min(1, strength)));
        Stamps.paint(g2, new CrackleLook(steps, crackle, scale), (float) site.x(), (float) site.y(), r + scale * 0.15,
                g -> {
                    Shape ring = jaggedRing(r, scale * 0.04, crackle);
                    SpellArt.stroke(g, ring, scale * 0.1, EffectLooks.color(EffectLook.STORM_BLAST), 0.35);
                    SpellArt.stroke(g, ring, scale * 0.03, STORM_LINE, 0.9);
                });
        g2.setComposite(composite);
    }

    /**
     * A hex's blast: a soft bloom in its colour, its motes rising once, and plain rings running out to the core and then
     * the edge.
     */
    private static void hexBlast(ImpactSite site, SpellBlastDraw blast) {
        double p = blast.progress();
        double o = Easing.out(p);
        double fade = 1 - p;
        site.scorch(blast.edge() * ImpactSite.stepped(0.5 + 0.5 * o), EffectLook.HEXER_DETONATION, 0.55 * fade);
        blastRings(blast, (r, strength) -> site.ring(r, HEX_RING, strength));
        site.stand(StandingMotif.FLASH, EffectLook.HEXER_DETONATION, 0, 0, 0, FLASH_HEIGHT, 0.16 * (1 - 0.5 * o), 0.5 * fade, 0);
        for (int i = 0; i < HEX_MOTES; i++) {
            double a = i * Math.PI * 2 / HEX_MOTES + p;
            site.stand(StandingMotif.BEAD, EffectLook.HEXER_DETONATION, 0, Math.cos(a) * 0.2 * (0.5 + o),
                    Math.sin(a) * 0.1 * (0.5 + o), 0.15 + 0.4 * o, 0.022, fade, 0);
        }
    }

    /** A circle of {@code r} round its middle whose points swing in and out by up to {@code jitter}. */
    private static Path2D.Double jaggedRing(double r, double jitter, int seed) {
        int points = Math.max(16, (int) Math.ceil(r * 1.2));
        Path2D.Double ring = new Path2D.Double();
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            double rr = r + (ParticleArt.hash(seed, i) - 0.5) * 2 * jitter;
            if (i == 0) {
                ring.moveTo(Math.cos(a) * rr, Math.sin(a) * rr);
            } else {
                ring.lineTo(Math.cos(a) * rr, Math.sin(a) * rr);
            }
        }
        ring.closePath();
        return ring;
    }
}
