package td.ui.tower;

import td.ui.enemy.EnemySprites;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.ShockDraw;
import td.ui.render.SpellBlastDraw;
import td.ui.render.SpellBlastGroundDraw;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import java.util.function.Consumer;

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
    /** How far past its edge a blast reaches on the ground, in cells. */
    private static final double LIES_PAST = 0.3;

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

    /** What a blast throws up; what it lays flat is {@link #ground}. */
    static void standing(Graphics2D g2, SpellBlastDraw blast) {
        inCells(g2, blast, switch (blast.look()) {
            case STONE -> StoneBlastArt::standing;
            case STORM -> StormBlastArt::standing;
            case HEX -> HexBlastArt::standing;
        });
    }

    /** What a blast lays on the ground: where its full damage ends, and where its edge does. */
    static void ground(Graphics2D g2, SpellBlastGroundDraw lying) {
        SpellBlastDraw blast = lying.blast();
        BlastPen.still(g2, lying, blast.x(), blast.y(), blast.edge() + blast.scale() * LIES_PAST, 0, g -> inCells(g, blast, switch (blast.look()) {
            case STONE -> StoneBlastArt::ground;
            case STORM -> StormBlastArt::ground;
            case HEX -> HexBlastArt::ground;
        }));
    }

    private static void inCells(Graphics2D g2, SpellBlastDraw blast, Consumer<ShellBlast> painting) {
        double cell = blast.scale();
        BlastPen.round(g2, blast.x(), blast.y(), cell, pen -> painting.accept(new ShellBlast(pen,
                Easing.clamp01(blast.progress()), blast.core() / cell, blast.edge() / cell, blast.seed())));
    }
}
