package td.ui.enemy;

import td.ui.enemy.TowerConcepts.Works;
import td.ui.paint.SceneLight;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the effects revamp's shots in flight: small painted things with a soft wake or a trail of a few
 * painted puffs. Lab code: positions in cells round a panel's ground point, {@code z} the height of the flight.
 */
final class ShotConcepts {

    /** A Sniper round's look. */
    enum Round {
        PLAIN(new Color(0xe8d8a8), new Color(0xfff4d8)),
        CRIT(Color.WHITE, Color.WHITE),
        FOURTH_SHOT(new Color(0xff5a4a), Color.WHITE),
        HOLLOW_POINT(new Color(0xff8a3a), new Color(0xffc890)),
        SILVER_ROUND(new Color(0xc8d0dc), new Color(0xf4f8ff));

        final Color wake;
        final Color body;

        Round(Color wake, Color body) {
            this.wake = wake;
            this.body = body;
        }
    }

    /** A Mortar shell kind: its body, its band and its trail. */
    enum Shell {
        NORMAL(new Color(0x4a4e58), new Color(0x8a90a0), new Color(0x707078)),
        HEAVY(new Color(0x3e4048), new Color(0xf2d28a), new Color(0x6a6a70)),
        NUKE(new Color(0x3a4030), new Color(0xc8f04a), new Color(0x8a9a60)),
        NAPALM(new Color(0x5a3a2a), new Color(0xff7a2a), new Color(0x4a3a36)),
        TAR(new Color(0x2a2230), new Color(0xc4b4dc), new Color(0x2a2230)),
        CRYO(new Color(0x4a6070), new Color(0xaae6ff), new Color(0xd8f0ff)),
        FLARE(new Color(0x6a6050), new Color(0xfff2a8), new Color(0xffe08a));

        final Color body;
        final Color band;
        final Color trail;

        Shell(Color body, Color band, Color trail) {
            this.body = body;
            this.band = band;
            this.trail = trail;
        }
    }

    private ShotConcepts() {
    }

    // ------------------------------------------------------------------ ground marks under a flight

    /** The small shadow a thing in flight casts on the ground under it, fainter the higher it flies. */
    static void shadow(Graphics2D g, double x, double y, double z, double size, double cx, double cy, double cell) {
        double a = 0.32 / (1 + z * 0.8);
        double rx = size * cell * (1 + z * 0.2);
        g.setColor(new Color(0, 0, 0, (int) (255 * a)));
        g.fill(new Ellipse2D.Double(cx + x * cell - rx, cy + y * cell - rx * 0.45, rx * 2, rx * 0.9));
    }

    /** A soft wake: a tapered translucent band from the tail to the tip, a brighter thread down its middle. */
    static void wake(Graphics2D g, double x0, double y0, double x1, double y1, double width, Color c, double a) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double len = Math.hypot(dx, dy);
        if (len < 0.5) {
            return;
        }
        double nx = -dy / len;
        double ny = dx / len;
        Path2D.Double band = new Path2D.Double();
        band.moveTo(x0, y0);
        band.lineTo(x1 + nx * width, y1 + ny * width);
        band.lineTo(x1 - nx * width, y1 - ny * width);
        band.closePath();
        g.setColor(alpha(c, a * 0.3));
        g.fill(band);
        Path2D.Double core = new Path2D.Double();
        core.moveTo(x0 + dx * 0.35, y0 + dy * 0.35);
        core.lineTo(x1 + nx * width * 0.35, y1 + ny * width * 0.35);
        core.lineTo(x1 - nx * width * 0.35, y1 - ny * width * 0.35);
        core.closePath();
        g.setColor(alpha(mix(c, Color.WHITE, 0.4), a * 0.6));
        g.fill(core);
    }

    // ------------------------------------------------------------------ the Sniper

    /** A round in flight at ({@code x}, {@code y}, {@code z}) heading {@code (dx, dy)} in plan: a lit sliver and its wake. */
    static void bullet(Graphics2D g, Round round, double x, double y, double z, double dx, double dy, double cx, double cy,
            double cell, SceneLight light) {
        double len = Math.hypot(dx, dy);
        double ux = dx / len;
        double uy = dy / len;
        double sx = cx + x * cell;
        double sy = cy + y * cell + EffectConcepts.up(z, cell);
        double wakeLength = (round == Round.FOURTH_SHOT ? 1.1 : 0.85) * cell;
        double width = (round == Round.FOURTH_SHOT ? 0.06 : 0.035) * cell;
        wake(g, sx - ux * wakeLength, sy - uy * wakeLength, sx, sy, width, round.wake, 0.85);
        if (round == Round.SILVER_ROUND) {
            for (int i = 1; i <= 3; i++) {
                double back = 0.18 * i * cell;
                EffectConcepts.glow(g, sx - ux * back, sy - uy * back + (i % 2 == 0 ? 2 : -2), 0.05 * cell, Color.WHITE, 0.7);
            }
        }
        double size = round == Round.FOURTH_SHOT ? 1.6 : 1;
        EffectConcepts.paint(g, cx, cy, cell, light, 3, 1, w -> {
            w.limb(x - ux * 0.09 * size, y - uy * 0.09 * size, z, 0.022 * size, x + ux * 0.05 * size, y + uy * 0.05 * size, z,
                    0.012 * size, round == Round.SILVER_ROUND ? new Color(0xc8d0dc) : new Color(0xc8a050));
            w.lamp(x + ux * 0.05 * size, y + uy * 0.05 * size, z, 0.014 * size, round.body);
            w.halo(x + ux * 0.04 * size, y + uy * 0.04 * size, z, (round == Round.CRIT || round == Round.FOURTH_SHOT ? 0.16 : 0.09)
                    * size, round.wake, 0.6);
        });
        shadow(g, x, y + 0.25, 0, 0.03, cx, cy, cell);
    }

    /** The laser: a hairline over a faint halo of its colour, and a small dot where it lands. */
    static void laser(Graphics2D g, double x0, double y0, double x1, double y1, Color c, double t) {
        double shimmer = 0.85 + 0.15 * Math.sin(t * 9);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(c, 0.16 * shimmer));
        g.draw(new java.awt.geom.Line2D.Double(x0, y0, x1, y1));
        g.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(mix(c, Color.WHITE, 0.3), 0.85 * shimmer));
        g.draw(new java.awt.geom.Line2D.Double(x0, y0, x1, y1));
        EffectConcepts.glow(g, x1, y1, 7, c, 0.7);
        g.setColor(mix(c, Color.WHITE, 0.6));
        g.fill(new Ellipse2D.Double(x1 - 1.6, y1 - 1.6, 3.2, 3.2));
    }

    // ------------------------------------------------------------------ the Burst family

    /** A stone of the Burst in flight: a plain stone, a knapped flint, a stone set with spikes, or a larger hard one. */
    static Works stone(Works w, String kind, double x, double y, double z) {
        switch (kind) {
            case "flint" -> w.shard(x, y, z - 0.05, 0.12, 0.045, 0.6, 0.6, new Color(0x3a3a44), 2);
            case "spiked" -> {
                w.stone(x, y, z, 0.065, new Color(0x8a8070));
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2 / 5 + 0.3;
                    w.limb(x + Math.cos(a) * 0.05, y + Math.sin(a) * 0.03, z + Math.sin(a) * 0.04, 0.014,
                            x + Math.cos(a) * 0.11, y + Math.sin(a) * 0.06, z + Math.sin(a) * 0.09, 0.002, new Color(0xc8c0b0));
                }
            }
            case "hard" -> w.stone(x, y, z, 0.09, new Color(0x55525a)).lamp(x - 0.025, y, z + 0.055, 0.04,
                    new Color(0x9a98a4));
            case "charged" -> {
                w.stone(x, y, z, 0.07, new Color(0x8a8aa0));
                w.halo(x, y, z, 0.22, new Color(0x8496ff), 0.7);
                w.lamp(x + 0.05, y, z + 0.05, 0.012, new Color(0xe0e8ff));
                w.lamp(x - 0.04, y, z - 0.04, 0.01, new Color(0xe0e8ff));
            }
            // a light top plane, so a grey stone still reads on a grey floor
            default -> w.stone(x, y, z, 0.07, new Color(0x8a8070)).lamp(x - 0.02, y, z + 0.04, 0.032, new Color(0xd8cfbc));
        }
        return w;
    }

    /** A spell orb: a lamp-toned ball with a short tail; ball lightning crackles, the arcane orb has two motes round it. */
    static Works orb(Works w, boolean lightning, double x, double y, double z, double ux, double t) {
        Color c = lightning ? new Color(0x8496ff) : new Color(0xb88ae8);
        Color hot = mix(c, Color.WHITE, 0.6);
        for (int i = 1; i <= 3; i++) {
            w.lamp(x - ux * 0.07 * i, y, z + 0.01 * i, 0.04 - 0.009 * i, mix(c, Color.WHITE, 0.3 - 0.08 * i));
        }
        w.lamp(x, y, z, 0.06, hot).halo(x, y, z, 0.26, c, 0.8);
        if (lightning) {
            for (int i = 0; i < 2; i++) {
                double a = t * 4 + i * 2.4;
                w.flow(x + Math.cos(a) * 0.04, y, z + Math.sin(a) * 0.04, 0.008, x + Math.cos(a + 0.4) * 0.11, y,
                        z + Math.sin(a + 0.4) * 0.11, 0.003, Color.WHITE);
            }
        } else {
            for (int i = 0; i < 2; i++) {
                double a = t * 2.5 + i * Math.PI;
                EffectConcepts.bead(w, x + Math.cos(a) * 0.11, y + Math.sin(a) * 0.05, z + Math.sin(a) * 0.04, 0.014, c);
            }
        }
        return w;
    }

    /** A hex a curse carries: its glyph and its colour. */
    enum Hex {
        DOOM(new Color(190, 90, 255)),
        BLIGHT(new Color(70, 214, 168)),
        BACKLASH(new Color(255, 70, 120));

        final Color color;

        Hex(Color color) {
            this.color = color;
        }
    }

    /**
     * A curse in flight: a tail of beads of its hex's colour, a dark kernel with the hex's glyph in it, ringed by six
     * rune strokes that turn as it flies, so the hex reads by its glyph as well as its colour. A Doom carries the head
     * that will bite, drawn as the bite draws it, its horns breaking out through the ring. Below 2x the ring is
     * dropped and the kernel and its glyph take its room, so the glyph keeps its pixels.
     */
    static void curse(Graphics2D g, Hex hex, Color c, double x, double y, double z, double ux, double turn, double a,
            double cx, double cy, double cell, SceneLight light, long seed) {
        boolean ringed = cell >= RING_FROM * EffectConceptSheets.CELL;
        double grow = ringed ? 1 : SMALL_GROWTH;
        EffectConcepts.paint(g, cx, cy, cell, light, seed, a, w -> {
            for (int i = 1; i <= 3; i++) {
                EffectConcepts.bead(w, x - ux * 0.1 * i, y, z + 0.015 * i, 0.017 - 0.003 * i, c);
            }
            w.halo(x, y, z, 0.28, c, 0.55);
            w.ball(x, y, z, 0.075 * grow, mix(new Color(0x140a1e), c, 0.25));
        });
        double sx = cx + x * cell;
        double sy = cy + y * cell + EffectConcepts.up(z, cell);
        if (ringed) {
            double r = 0.11 * cell;
            java.awt.geom.Ellipse2D.Double whole = new java.awt.geom.Ellipse2D.Double(sx - r, sy - r, r * 2, r * 2);
            g.setStroke(new BasicStroke((float) (0.035 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(alpha(c, 0.18 * a));
            g.draw(whole);
            g.setStroke(new BasicStroke((float) Math.max(1.1, 0.012 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(alpha(mix(c, Color.WHITE, 0.3), 0.95 * a));
            double start = Math.toDegrees(turn);
            for (int i = 0; i < 6; i++) {
                g.draw(new java.awt.geom.Arc2D.Double(sx - r, sy - r, r * 2, r * 2, start + i * 60, 38,
                        java.awt.geom.Arc2D.OPEN));
                double t = Math.toRadians(start + i * 60 + 49);
                g.draw(new java.awt.geom.Line2D.Double(sx + Math.cos(t) * r * 0.84, sy - Math.sin(t) * r * 0.84,
                        sx + Math.cos(t) * r * 1.16, sy - Math.sin(t) * r * 1.16));
            }
        }
        double s = 0.058 * cell * grow;
        if (hex == Hex.DOOM) {
            // the head that will bite, as it bites: a dark mass rimmed in the hex's colour, its slit eyes glowing pale
            double size = DEMON_SIZE * s;
            java.awt.geom.Area head = new java.awt.geom.Area(glyph(hex, sx, sy, s));
            if (!ringed) {
                // at play size the horns splay out from their roots past the kernel, a wide V apart from a drop or a heart
                // by shape: the brow and the shut jaw, with the horns turned out in place of their own
                double upper = sy + DEMON_UPPER * size;
                head = new java.awt.geom.Area(SignConcepts.paintedBrow(sx, upper, size));
                head.add(new java.awt.geom.Area(SignConcepts.paintedJaw(sx, upper, size)));
                for (int side = -1; side <= 1; side += 2) {
                    double rx = sx + side * size * 0.25;
                    double ry = upper - size * 0.5;
                    java.awt.geom.AffineTransform grown = java.awt.geom.AffineTransform.getTranslateInstance(rx, ry);
                    grown.rotate(side * SMALL_SPLAY);
                    grown.scale(SMALL_HORNS, SMALL_HORNS);
                    grown.translate(-rx, -ry);
                    head.add(new java.awt.geom.Area(grown.createTransformedShape(SignConcepts.paintedHorn(sx, upper, size, side))));
                }
            }
            g.setStroke(new BasicStroke((float) Math.max(1, 0.018 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(alpha(mix(c, Color.WHITE, 0.2), a));
            g.draw(head);
            g.setColor(alpha(SignConcepts.DEMON_BASE, a));
            g.fill(head);
            g.setColor(alpha(mix(c, Color.WHITE, 0.85), a));
            for (int side = -1; side <= 1; side += 2) {
                g.fill(SignConcepts.demonEye(sx, sy + DEMON_UPPER * size, size, side));
            }
            return;
        }
        g.setColor(alpha(mix(c, Color.WHITE, 0.55), a));
        g.fill(glyph(hex, sx, sy, s));
    }

    /** The Doom's head as a glyph: how wide against the glyph's reach, and where its teeth lie below its middle. */
    private static final double DEMON_SIZE = 2.3;
    private static final double DEMON_UPPER = 0.37;
    /** From what zoom a curse wears its rune ring, and how much its kernel and glyph grow into the room below it. */
    private static final double RING_FROM = 2;
    private static final double SMALL_GROWTH = 1.35;
    /** How much the Doom glyph's horns grow from their roots below 2x. */
    private static final double SMALL_HORNS = 1.6;
    /** How far below 2x the Doom glyph's horns turn out from their roots, in radians: a wide V, unlike a heart's lobes. */
    private static final double SMALL_SPLAY = 0.45;

    /** A hex's glyph centred on ({@code x}, {@code y}), {@code s} pixels from its centre to its edge: flat, no outline. */
    static java.awt.Shape glyph(Hex hex, double x, double y, double s) {
        java.awt.geom.Area shape;
        switch (hex) {
            case DOOM -> {
                // the Doom's own head with its jaw shut: the brow and two swept horns
                double size = DEMON_SIZE * s;
                double upper = y + DEMON_UPPER * size;
                shape = new java.awt.geom.Area(SignConcepts.paintedHead(x, upper, size));
                shape.add(new java.awt.geom.Area(SignConcepts.paintedJaw(x, upper, size)));
            }
            case BLIGHT -> {
                // a drop
                Path2D.Double drop = new Path2D.Double();
                drop.moveTo(x, y - s * 1.1);
                drop.curveTo(x + s * 0.25, y - s * 0.55, x + s * 0.85, y - s * 0.05, x + s * 0.8, y + s * 0.38);
                drop.curveTo(x + s * 0.75, y + s * 0.95, x - s * 0.75, y + s * 0.95, x - s * 0.8, y + s * 0.38);
                drop.curveTo(x - s * 0.85, y - s * 0.05, x - s * 0.25, y - s * 0.55, x, y - s * 1.1);
                shape = new java.awt.geom.Area(drop);
            }
            default -> {
                // a heart broken down its middle
                Path2D.Double heart = new Path2D.Double();
                heart.moveTo(x, y + s);
                heart.curveTo(x - s * 1.2, y + s * 0.1, x - s * 1.05, y - s * 1.0, x, y - s * 0.4);
                heart.curveTo(x + s * 1.05, y - s * 1.0, x + s * 1.2, y + s * 0.1, x, y + s);
                shape = new java.awt.geom.Area(heart);
                Path2D.Double crack = new Path2D.Double();
                crack.moveTo(x + s * 0.05, y - s * 0.45);
                crack.lineTo(x - s * 0.2, y);
                crack.lineTo(x + s * 0.15, y + s * 0.3);
                crack.lineTo(x - s * 0.05, y + s * 1.05);
                shape.subtract(new java.awt.geom.Area(new BasicStroke((float) (s * 0.22)).createStrokedShape(crack)));
            }
        }
        return shape;
    }

    /** Lightning from one point to another: a flat ribbon of a few straight segments with a halo, white at its core. */
    static void lightning(Graphics2D g, double x0, double y0, double x1, double y1, Color c, double width, long seed, double a) {
        int segments = 4;
        java.util.Random random = new java.util.Random(seed);
        double dx = x1 - x0;
        double dy = y1 - y0;
        double len = Math.hypot(dx, dy);
        double nx = -dy / len;
        double ny = dx / len;
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x0, y0);
        for (int i = 1; i < segments; i++) {
            double s = i / (double) segments;
            double off = (random.nextDouble() - 0.5) * len * 0.22;
            path.lineTo(x0 + dx * s + nx * off, y0 + dy * s + ny * off);
        }
        path.lineTo(x1, y1);
        g.setStroke(new BasicStroke((float) (width * 4), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(c, 0.14 * a));
        g.draw(path);
        g.setStroke(new BasicStroke((float) (width * 1.8), BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER));
        g.setColor(alpha(mix(c, Color.WHITE, 0.3), 0.75 * a));
        g.draw(path);
        g.setStroke(new BasicStroke((float) Math.max(0.8, width * 0.6), BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER));
        g.setColor(alpha(Color.WHITE, 0.95 * a));
        g.draw(path);
    }

    // ------------------------------------------------------------------ the Beacon

    /** The reveal ray: a hairline over a faint halo from the lantern to the enemy it just uncovered, fading as it goes. */
    static void revealRay(Graphics2D g, double x0, double y0, double x1, double y1, double cell, double a) {
        Color c = new Color(255, 250, 225);
        java.awt.geom.Line2D.Double ray = new java.awt.geom.Line2D.Double(x0, y0, x1, y1);
        g.setStroke(new BasicStroke((float) (0.06 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(new Color(0xffe2a0), 0.2 * a));
        g.draw(ray);
        g.setStroke(new BasicStroke((float) Math.max(1.1, 0.014 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(c, 0.95 * a));
        g.draw(ray);
        EffectConcepts.glow(g, x1, y1, 0.3 * cell, new Color(0xfff4d0), 0.55 * a);
    }

    /**
     * The Spotlight's beam on the enemy the Beacon holds: a soft band widening from the lantern, brightest where it
     * lands, a lit pool round the enemy's feet; steady while it holds.
     */
    static void spotlight(Graphics2D g, double x0, double y0, double x1, double y1, double cell, Color c) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double len = Math.hypot(dx, dy);
        double nx = -dy / len;
        double ny = dx / len;
        double top = 0.05 * cell;
        double bottom = 0.17 * cell;
        Path2D.Double band = new Path2D.Double();
        band.moveTo(x0 + nx * top, y0 + ny * top);
        band.lineTo(x1 + nx * bottom, y1 + ny * bottom);
        band.lineTo(x1 - nx * bottom, y1 - ny * bottom);
        band.lineTo(x0 - nx * top, y0 - ny * top);
        band.closePath();
        g.setPaint(new java.awt.GradientPaint((float) x0, (float) y0, alpha(c, 0.1), (float) x1, (float) y1, alpha(c, 0.4)));
        g.fill(band);
        g.setStroke(new BasicStroke((float) Math.max(1, 0.01 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(mix(c, Color.WHITE, 0.5), 0.45));
        g.draw(new java.awt.geom.Line2D.Double(x0, y0, x1, y1));
        EffectConcepts.glow(g, x1, y1 + 0.02 * cell, 0.42 * cell, c, 0.5);
    }

    // ------------------------------------------------------------------ the Mortar

    /** A shell in flight along {@code (ux, uz)}: a body with a nose and its kind's colour band. */
    static Works shell(Works w, Shell shell, double x, double y, double z, double ux, double uz, double size) {
        double len = 0.16 * size;
        double r = 0.06 * size;
        double nz = uz;
        // fins at the tail, a body, an ogive nose, and the kind's band painted round the body
        w.plate(x - ux * len * 1.05, y, z - nz * len * 1.05, new double[] {ux * r * 0.9, 0, nz * r * 0.9},
                new double[] {0, 0, r * 1.25}, 1.6, mix(shell.body, Color.BLACK, 0.2), mix(shell.body, Color.BLACK, 0.35));
        w.limb(x - ux * len, y, z - nz * len, r * 0.78, x + ux * len * 0.25, y, z + nz * len * 0.25, r, shell.body);
        w.limb(x + ux * len * 0.25, y, z + nz * len * 0.25, r, x + ux * len * 1.05, y, z + nz * len * 1.05, r * 0.18,
                mix(shell.body, Color.WHITE, 0.15));
        w.mark(shell.band, r * 0.55, new double[] {0, 1, 0.42}, x - ux * len * 0.1, y - r * 0.5, z + r * 0.85,
                x - ux * len * 0.1, y + r * 0.5, z - r * 0.85);
        if (shell == Shell.NUKE || shell == Shell.FLARE) {
            w.halo(x, y, z, 0.24 * size, shell.band, shell == Shell.NUKE ? 0.45 : 0.7);
        }
        return w;
    }

    /** What a shell leaves behind it in flight: each point {x, z} behind it on its arc, or {x, z, y} off its line. */
    static void trail(Graphics2D g, Shell shell, double[][] behind, double cx, double cy, double cell, SceneLight light,
            double t) {
        trail(g, shell, behind, cx, cy, cell, light, t, 1);
    }

    /** The same, {@code wide} as wide: a Normal carrying a share of a payload trails it thinner than the payload's shell. */
    static void trail(Graphics2D g, Shell shell, double[][] behind, double cx, double cy, double cell, SceneLight light,
            double t, double wide) {
        for (int k = 0; k < behind.length; k++) {
            int i = k;
            double x = behind[i][0];
            double z = behind[i][1];
            double y = behind[i].length > 2 ? behind[i][2] : 0;
            double age = (i + 1) / (double) (behind.length + 1);
            double fade = 1 - age;
            switch (shell) {
                case NORMAL, HEAVY -> {
                    if (i < 2) {
                        EffectConcepts.paint(g, cx, cy, cell, light, 60 + i, 0.45 * fade,
                                w -> EffectConcepts.puff(w, x, y, z - 0.05, (0.05 + 0.03 * age) * wide, shell.trail));
                    }
                }
                case NUKE, CRYO -> EffectConcepts.paint(g, cx, cy, cell, light, 60 + i, 0.75 * fade,
                        w -> EffectConcepts.puff(w, x, y, z - 0.05, (0.05 + 0.05 * age) * wide, shell.trail));
                case NAPALM -> EffectConcepts.paint(g, cx, cy, cell, light, 60 + i, 0.9 * fade, w -> {
                    if (i < 2) {
                        EffectConcepts.tongue(w, x, y, z - 0.04, (0.17 - 0.04 * i) * wide, 0.055 * wide, -0.12 * wide, EffectConcepts.FIRE,
                                EffectConcepts.FIRE_HOT, EffectConcepts.FIRE_CORE);
                    } else {
                        EffectConcepts.puff(w, x, y, z - 0.04, (0.045 + 0.045 * age) * wide, EffectConcepts.SMOKE);
                    }
                });
                case TAR -> EffectConcepts.paint(g, cx, cy, cell, light, 60 + i, fade, w -> {
                    double drop = age * 0.25;
                    w.ball(x, y, z - drop, (0.03 - 0.008 * age) * wide, EffectConcepts.TAR);
                    w.lamp(x - 0.006, 0, z - drop + 0.012, 0.005 * wide, new Color(0x9a8ab0));
                });
                case FLARE -> EffectConcepts.paint(g, cx, cy, cell, light, 60 + i, fade,
                        w -> EffectConcepts.bead(w, x, y, z, (0.012 * fade + 0.004) * wide, shell.band));
            }
            if (shell == Shell.CRYO && i % 2 == 1) {
                EffectConcepts.paint(g, cx, cy, cell, light, 70 + i, fade,
                        w -> EffectConcepts.shard(w, x + 0.02, y + 0.02, z - 0.08, 0.04 * wide, 0.018 * wide, 0.4, t + i, new Color(0xd8f4ff)));
            }
        }
    }

    // ------------------------------------------------------------------ the Aerie

    /** An Aerie missile along {@code (ux, uy)}: a faceted crystal dart (Frost, Ruby) or a pale wisp (Shade). */
    static Works missile(Works w, String kind, double x, double y, double z, double ux, double uy) {
        Color c = switch (kind) {
            case "ruby" -> new Color(0xd8455c);
            case "shade" -> new Color(0x8a8ea8);
            default -> new Color(0x9fdcf2);
        };
        if (kind.equals("shade")) {
            for (int i = 0; i < 4; i++) {
                double back = 0.04 * i;
                w.sheer(x - ux * back, y - uy * back, z, 0.045 - 0.008 * i, mix(c, Color.WHITE, 0.2), 0.6 - 0.12 * i);
            }
            return w.ball(x + ux * 0.01, y + uy * 0.01, z, 0.02, new Color(0x2a2c38));
        }
        double h = 0.24;
        w.plate(x, y, z, new double[] {ux * h * 0.5, uy * h * 0.5, 0}, new double[] {0, 0, 0.05}, 2,
                mix(c, Color.WHITE, 0.35), mix(c, Color.BLACK, 0.25));
        w.plate(x, y + 0.004, z - 0.004, new double[] {ux * h * 0.45, uy * h * 0.45, 0}, new double[] {0, 0.045, 0}, 2,
                mix(c, Color.BLACK, 0.1), mix(c, Color.BLACK, 0.35));
        return w.halo(x + ux * 0.06, y + uy * 0.06, z, 0.1, c, 0.45);
    }
}
