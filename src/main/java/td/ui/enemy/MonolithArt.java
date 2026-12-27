package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.Stamps;
import td.ui.render.EnemyLook;
import td.ui.render.MonolithBossDraw;
import td.ui.render.MonolithDraw;
import td.ui.render.MonolithRiftDraw;
import td.ui.render.MonolithSeamDraw;
import td.ui.render.MonolithStonesDraw;
import td.ui.render.MonolithStonesDraw.Half;
import td.util.ThreadConfined;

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

/** Paints the stones that float round the Monolith, and the rift it opens: black, its torn edge alight. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MonolithArt {

    /** The far side of the circling stones is this much flatter than it is wide, and of those in the gate. */
    private static final double RING_TILT = 0.5;
    private static final double GATE_TILT = 0.94;
    private static final Color STONE = new Color(0x6E6A92);
    private static final Color STONE_LIT = new Color(0xA39EC6);
    private static final Color STONE_DARK = new Color(0x3C3856);
    /** The same stone stood up as a gate, against its light. */
    private static final Color GATE_STONE = new Color(0x3E3A5C);
    private static final Color GATE_STONE_LIT = new Color(0x5E5985);
    private static final Color GATE_STONE_DARK = new Color(0x201C34);
    private static final Color VOID = BossLooks.of(EnemyLook.MONOLITH).dark();
    private static final Color VIOLET = new Color(0xA46BFF);
    private static final int SLAB_SHAPES = 4;
    private static final int GATE_CORNERS = 9;
    private static final int VOID_TIPS = 7;
    private static final int MAW_TIPS = 11;
    private static final int TAKEN_STONES = 8;
    /** The rift that takes it: the outline of it, shares of its width and its height. */
    private static final double[][] RIFT = {{0, -1}, {0.5, -0.5}, {0.35, -0.3}, {1, 0.06}, {0.4, 0.42}, {0, 0.75}, {-0.5, 0.4},
        {-0.42, 0.24}, {-1, -0.1}, {-0.42, -0.5}};
    /** When in its end its stones stop flying out, when the rift has drawn them in, and when it has shut. */
    private static final double HANGS = 0.34;
    private static final double DRAWN_IN = 0.8;
    private static final double SHUT = 0.9;

    /**
     * Each stone floats in a time of its own, all in shares of its height: how high over the ground, how far up and down
     * and how fast, how far it drifts aside of its place and how fast, and how far it tilts, in radians.
     */
    private static final double FLOATS = 0.3;
    private static final double BOBS = 0.13;
    private static final double BOB_RATE = 1.5;
    private static final double DRIFTS = 0.12;
    private static final double DRIFT_RATE = 0.7;
    private static final double TILTS = 0.13;
    private static final Color SHADOW = new Color(0x05030A);
    /** How dark a stone's shadow is, less the higher it floats. */
    private static final double SHADE = 0.5;

    /** In cells: the thinnest a slab's vein and its edge are drawn, and the room its picture has round it. */
    private static final double LEAST_VEIN = 0.01875;
    private static final double LEAST_EDGE = 0.0125;
    private static final float ROOM_CELLS = 0.0625f;

    /**
     * A splinter of stone in one of its shapes, {@code gate} of the way from the circling stones' tones to the gate's; if
     * {@code lit}, {@code light} burns in its vein and round its edge.
     */
    private record Slab(int shape, boolean lit, Color light, double gate) {
    }

    /** How a stone stands in the ring: at what angle, and how far out of the ground. */
    private record Standing(double angle, double grown) {
    }

    /** Where a stone floats aside of its place, how far down of where it hangs, and how it tilts: {@code size} tall at {@code seconds}. */
    private record Floating(double aside, double along, double bob, double tilt) {

        static Floating of(int stone, double seconds, double size) {
            // No two rates are alike, so no two stones ever move as one.
            double rate = 0.8 + 0.4 * Noise.of(stone + 51);
            double at = stone * 2.4;
            return new Floating(size * DRIFTS * Math.sin(seconds * DRIFT_RATE * rate + at), size * DRIFTS * Math.cos(seconds * DRIFT_RATE * 1.3 * rate + at * 1.7),
                    size * BOBS * Math.sin(seconds * BOB_RATE * rate + at), TILTS * Math.sin(seconds * 0.9 * rate + at * 0.6));
        }
    }

    private record SlabPicture(Slab slab, int size, int scale) {
    }

    private MonolithArt() {
    }

    static void paintOf(Graphics2D g2, MonolithBossDraw draw, int scale) {
        switch (draw) {
            case MonolithStonesDraw stones -> paintStones(g2, stones, scale);
            case MonolithDraw monolith -> paint(g2, monolith, scale);
            case MonolithSeamDraw seam -> MonolithSeamArt.paintSeam(g2, seam);
            case MonolithRiftDraw rift -> MonolithRiftArt.paint(g2, rift, scale);
        }
    }

    static void paint(Graphics2D g2, MonolithDraw draw, int scale) {
        switch (draw.piece()) {
            case VOID -> paintVoid(g2, draw, VOID_TIPS);
            case MAW -> paintVoid(g2, draw, MAW_TIPS);
            case TAKEN -> paintTaken(g2, draw, scale);
        }
    }

    static void paintStones(Graphics2D g2, MonolithStonesDraw stones, int scale) {
        Color light = BossArt.lightOf(EnemyLook.MONOLITH, stones.last());
        if (stones.gate() > 0f && stones.half() == Half.BEHIND) {
            paintGate(g2, stones, light);
        }
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(stones.alpha(), 0f, 1f)));
        int old = stones.count() - MonolithStonesDraw.JOINING;
        double spacing = EnemyEffects.TAU / (old + MonolithStonesDraw.JOINING * stones.grown());
        for (int i = 0; i < stones.count(); i++) {
            double angle = stones.turn() + i * spacing;
            double grown = i < old ? 1 : Easing.clamp01(stones.grown() * MonolithStonesDraw.JOINING - (i - old));
            boolean behind = stones.gate() > 0.5f || Math.sin(angle) < 0;
            if (grown >= 0.05 && behind == (stones.half() == Half.BEHIND)) {
                paintStone(g2, stones, i, new Standing(angle, grown), light, scale);
            }
        }
        g2.setComposite(composite);
    }

    private static void paintStone(Graphics2D g2, MonolithStonesDraw stones, int i, Standing stands, Color light, int scale) {
        double cos = Math.cos(stands.angle());
        double sin = Math.sin(stands.angle());
        boolean lit = i < stones.lit();
        // One that has gone out hangs loose of the gate.
        double out = stones.radius() * (stones.gate() > 0f && !lit ? 1.14 : 1);
        Floating floats = Floating.of(i, stones.seconds(), stones.size());
        double loose = 1 - 0.7 * stones.gate();
        double groundX = stones.x() + cos * out + floats.aside() * loose;
        double groundY = stones.y() + sin * out * (RING_TILT + (GATE_TILT - RING_TILT) * stones.gate()) + floats.along() * loose;
        // One that joins comes up out of the ground.
        double lift = stones.size() * (FLOATS * stands.grown() - 0.35 * (1 - stands.grown())) * (1 - stones.gate()) - floats.bob() * loose;
        float x = (float) groundX;
        float y = (float) (groundY - lift);
        // Nearer is a little larger.
        int size = Math.max(2, (int) Math.round(stones.size() * stands.grown() * (1 + 0.16 * sin * (1 - stones.gate()))
                * (lit ? 1.08 : 0.94)));
        Slab slab = new Slab(i % SLAB_SHAPES, lit, light, stones.gate());
        if (stones.gate() < 1f) {
            shadow(g2, groundX, groundY + 0.5 * size, size, lift, (1 - stones.gate()) * stands.grown());
        }
        if (stones.flare() > 0f && lit) {
            Glows.paint(g2, x, y, size * 0.9, light, 0.7 * stones.flare());
        }
        if (stones.gate() <= 0f) {
            float reach = size / 2f + ROOM_CELLS * scale;
            Stamps.paintTurned(g2, new SlabPicture(slab, size, scale), x, y, floats.tilt(), -reach, -reach, reach, reach,
                    g -> drawSlab(g, slab, size, scale));
            return;
        }
        AffineTransform board = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(Math.atan2(sin, cos) * stones.gate() + floats.tilt() * loose);
        drawSlab(g2, slab, size, scale);
        g2.setTransform(board);
    }

    /** The shadow a stone {@code size} tall casts on the ground at ({@code x}, {@code y}) from {@code lift} over it. */
    private static void shadow(Graphics2D g2, double x, double y, double size, double lift, double shown) {
        double high = Easing.clamp01(lift / size);
        double wide = size * (0.3 - 0.08 * high);
        g2.setColor(EnemyEffects.faded(SHADOW, SHADE * (1 - 0.5 * high) * shown));
        g2.fill(new Ellipse2D.Double(x - wide, y - wide * 0.4, 2 * wide, 2 * wide * 0.4));
    }

    /** One of the stones the rift leaves as it takes it: loose, floating, then dragged down into the dark of {@code deep}. */
    static void paintLoose(Graphics2D g2, MonolithRiftDraw.Stone stone, Color deep, int scale) {
        shadow(g2, stone.x(), stone.y(), stone.size(), stone.lift() * 0.6, 1 - stone.down());
        AffineTransform board = g2.getTransform();
        g2.translate(stone.x(), stone.y() - stone.lift());
        g2.rotate(stone.turn());
        Color light = BeingPainter.mix(BossArt.lightOf(EnemyLook.MONOLITH, true), deep, stone.down());
        drawSlab(g2, new Slab(stone.number() % SLAB_SHAPES, stone.down() < 0.9f, light, stone.down()), stone.size(), scale);
        g2.setTransform(board);
    }

    /** What shows through the gate: the dark on the other side, its edge alight. */
    private static void paintGate(Graphics2D g2, MonolithStonesDraw stones, Color light) {
        double r = stones.radius() * 0.9 * stones.gate();
        double shown = stones.gate() * stones.alpha();
        Glows.paint(g2, stones.x(), stones.y(), r * 1.5, VIOLET, 0.5 * shown);
        double[][] corners = new double[GATE_CORNERS][];
        for (int i = 0; i < GATE_CORNERS; i++) {
            double angle = stones.turn() * 0.5 + i * EnemyEffects.TAU / GATE_CORNERS;
            corners[i] = new double[] {stones.x() + Math.cos(angle) * r, stones.y() + Math.sin(angle) * r * GATE_TILT};
        }
        Path2D.Double mouth = FlatShapes.polygon(corners);
        // It is black from the first: what grows is the hole.
        g2.setColor(EnemyEffects.faded(VOID, Math.min(1, 4 * stones.gate()) * stones.alpha()));
        g2.fill(mouth);
        edge(g2, mouth, r * 0.045, EnemyEffects.faded(light, shown));
    }

    private static void edge(Graphics2D g2, Path2D path, double width, Color color) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4));
        g2.setColor(color);
        g2.draw(path);
        g2.setStroke(stroke);
    }

    /** A hole torn in the ground with {@code tips} tips, breathing. */
    private static void paintVoid(Graphics2D g2, MonolithDraw draw, int tips) {
        double r = draw.reach() * (0.25 + 0.75 * draw.share()) * (1 + 0.04 * Math.sin(draw.seconds() * 1.3));
        Glows.paint(g2, draw.x(), draw.y(), r * 1.6, VIOLET, 0.5 * draw.share() * draw.alpha());
        Path2D.Double hole = BossShapes.jagged(draw.x(), draw.y(), r, tips, 0.42);
        edge(g2, hole, r * 0.16, EnemyEffects.faded(VIOLET, 0.3 * draw.alpha()));
        g2.setColor(EnemyEffects.faded(VOID, draw.alpha()));
        g2.fill(hole);
        edge(g2, hole, r * 0.05, EnemyEffects.faded(BossArt.lightOf(EnemyLook.MONOLITH, draw.last()), 0.9 * draw.alpha()));
    }

    /** Its stones burst outward and hang; a rift opens where it stood and draws them all in; it shuts. */
    private static void paintTaken(Graphics2D g2, MonolithDraw draw, int scale) {
        double t = draw.share();
        Color gold = BossArt.lightOf(EnemyLook.MONOLITH, true);
        double cell = draw.reach() / 3;
        double drawn = Math.pow(Easing.clamp01((t - HANGS) / (DRAWN_IN - HANGS)), 2);
        double open = Easing.out(t / 0.25) * (1 - Easing.inOut(DRAWN_IN, SHUT, t));
        double y = draw.y() - cell * 0.9;
        Glows.paint(g2, draw.x(), y, cell * 2.6, VIOLET, 0.5 * open);
        paintPull(g2, draw, drawn, open);
        double wide = cell * (0.32 + 0.3 * drawn) * open;
        double tall = cell * 2.1 * Math.min(1, open * 1.6);
        double[][] corners = new double[RIFT.length][];
        for (int i = 0; i < RIFT.length; i++) {
            corners[i] = new double[] {draw.x() + RIFT[i][0] * wide, y + RIFT[i][1] * tall};
        }
        Path2D.Double rift = FlatShapes.polygon(corners);
        edge(g2, rift, cell * 0.22, EnemyEffects.faded(VIOLET, 0.4 * open));
        g2.setColor(VOID);
        g2.fill(rift);
        edge(g2, rift, cell * 0.07, EnemyEffects.faded(gold, open));
        for (int i = 0; i < TAKEN_STONES && drawn < 1; i++) {
            paintTakenStone(g2, draw, i, Easing.out(t / HANGS), drawn, scale);
        }
        Glows.paint(g2, draw.x(), y, cell * 2.4, gold, 1 - Math.abs(t - SHUT) / 0.07);
        Glows.paint(g2, draw.x(), y, cell * 2.2, gold, 1 - t / 0.12);
    }

    private static void paintTakenStone(Graphics2D g2, MonolithDraw draw, int i, double out, double drawn, int scale) {
        double cell = draw.reach() / 3;
        double angle = i * EnemyEffects.TAU / TAKEN_STONES + 0.4 + 2.2 * drawn;
        double far = draw.reach() * (0.6 + 0.4 * Noise.of(i)) * (0.15 + 0.85 * out) * (1 - drawn);
        double hop = cell * (0.15 + 0.9 * drawn + 1.1 * Math.sin(Math.PI * out) * (1 - drawn));
        AffineTransform board = g2.getTransform();
        g2.translate(draw.x() + Math.cos(angle) * far, draw.y() + Math.sin(angle) * far * 0.75 - hop);
        g2.rotate(Noise.of(i + 9) * 4 + out * 2.5 + drawn * 4);
        drawSlab(g2, new Slab(i % SLAB_SHAPES, true, BossArt.lightOf(EnemyLook.MONOLITH, true), 1 - out), cell * (0.55 + 0.4 * Noise.of(i + 20)) * (1 - 0.75 * drawn),
                scale);
        g2.setTransform(board);
    }

    /** Tails of light along the ground, all running in. */
    private static void paintPull(Graphics2D g2, MonolithDraw draw, double drawn, double open) {
        g2.setColor(EnemyEffects.faded(VIOLET, 0.7 * open));
        for (int i = 0; i < MAW_TIPS && drawn > 0; i++) {
            double angle = i * EnemyEffects.TAU / MAW_TIPS + drawn * 1.2;
            double head = draw.reach() * (1.15 - EnemyEffects.frac(drawn * 1.6 + Noise.of(i)));
            double tail = head + draw.reach() * 0.5;
            double x = draw.x() + Math.cos(angle) * head;
            double y = draw.y() + Math.sin(angle) * head * 0.75;
            double aside = draw.reach() * 0.016;
            g2.fill(FlatShapes.polygon(new double[] {x - Math.sin(angle) * aside, y + Math.cos(angle) * aside},
                    new double[] {draw.x() + Math.cos(angle - 0.12) * tail, draw.y() + Math.sin(angle - 0.12) * tail * 0.75},
                    new double[] {x + Math.sin(angle) * aside, y - Math.cos(angle) * aside}));
        }
    }

    /** A tall splinter of stone {@code h} high, lit from the left. */
    private static void drawSlab(Graphics2D g, Slab slab, double h, int scale) {
        int shape = slab.shape();
        double w = h * (0.42 + 0.05 * (shape % 3));
        double lean = h * 0.07 * (shape % 2 == 0 ? 1 : -1);
        double ridge = w * (shape < 2 ? -0.1 : 0.15);
        double[][] outline = {{lean, -h / 2}, {w / 2 + lean, -h * 0.28}, {w / 2, h * 0.26}, {-lean * 0.5, h / 2}, {-w / 2, h * 0.3},
            {-w / 2 + lean, -h * 0.22}};
        g.setColor(BeingPainter.mix(STONE_DARK, GATE_STONE_DARK, slab.gate()));
        g.fill(FlatShapes.polygon(outline));
        g.setColor(BeingPainter.mix(STONE, GATE_STONE, slab.gate()));
        g.fill(FlatShapes.polygon(outline[0], new double[] {ridge + lean, -h * 0.2}, new double[] {ridge, h * 0.3}, outline[3],
                outline[4], outline[5]));
        g.setColor(BeingPainter.mix(STONE_LIT, GATE_STONE_LIT, slab.gate()));
        g.fill(FlatShapes.polygon(outline[0], new double[] {ridge + lean, -h * 0.2}, outline[5]));
        if (slab.lit()) {
            g.setStroke(new BasicStroke((float) Math.max(LEAST_VEIN * scale, h * 0.08), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(slab.light());
            g.draw(new Line2D.Double(ridge + lean * 0.4, -h * 0.14, ridge, h * 0.24));
            edge(g, FlatShapes.polygon(outline), Math.max(LEAST_EDGE * scale, h * 0.04), EnemyEffects.faded(slab.light(), 0.6));
        }
    }
}
