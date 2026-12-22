package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.paint.Stamps;
import td.ui.render.EnemyLook;
import td.ui.render.LandslideBossDraw;
import td.ui.render.LandslideDraw;
import td.ui.render.LandslideForestDraw;
import td.ui.render.LandslideLampsDraw;
import td.ui.render.LandslideLandDraw;
import td.ui.render.LandslideLinkDraw;
import td.ui.render.LandslideMountainDraw;
import td.ui.render.LandslideRocksDraw;
import td.ui.render.LandslideStarsDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints what the Landslide's stone does: cracks, bursts, rains down, and stands in cairns with a lamp on each. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LandslideArt {

    static final Color SHADE = new Color(0x57534F);
    static final Color STONE = new Color(0x7B766D);
    static final Color LIT = new Color(0xA39B88);
    static final Color MOSS = new Color(0x7DA64A);
    private static final Color DUST = new Color(0xB4AA96);
    private static final Color PALE = new Color(0xE4ECEE);
    static final Color LAMP = new Color(0xFFC23C);
    static final Color FLAME = new Color(0xFFF2C4);
    private static final int CRUMBS = 14;
    /** The outlines a rock may have, clockwise as the board shows them: a slab, a wedge and a lump. */
    private static final double[][][] ROCKS = {
        {{-0.95, -0.35}, {-0.2, -0.62}, {0.75, -0.5}, {1, 0.1}, {0.5, 0.6}, {-0.7, 0.45}},
        {{-0.8, -0.5}, {0.1, -0.75}, {1.1, 0.15}, {0.35, 0.62}, {-0.6, 0.7}},
        {{-0.55, -0.8}, {0.35, -0.9}, {0.85, -0.3}, {0.8, 0.45}, {0.1, 0.85}, {-0.75, 0.6}, {-0.95, -0.1}}};
    private static final double ROCK_FLAT = 0.85;
    private static final int LARGE_EVERY = 5;
    /** Where a rock lands, and its size. */
    private record Rock(double x, double y, double size) {
    }

    /** Where a crack runs from and to, in body radii, and how wide it opens. */
    private record Crack(Line2D course, double wide) {

        static Crack of(double fromX, double fromY, double toX, double toY, double wide) {
            return new Crack(new Line2D.Double(fromX, fromY, toX, toY), wide);
        }
    }

    /** The first parts the body, the rest leave it. */
    private static final List<Crack> CRACKS = List.of(
            Crack.of(0.1, -2, -0.05, 0.35, 0.13), Crack.of(0, -1.1, 0.85, -0.2, 0.06),
            Crack.of(0, -0.9, -0.9, -0.1, 0.06), Crack.of(0, -0.5, 0.5, 0.5, 0.04));
    private static final int CRACK_BENDS = 7;
    private static final int BOULDERS = 18;
    /** When the boulders land, as a share of how long they show. */
    private static final double LANDS = 0.28;
    private static final int RUBBLE = 6;
    private static final int DUST_POINTS = 11;
    /** A rock's fall: how long it takes, as a share of them all, from how high, in cells, and how far its dust goes. */
    private static final double FALLS_FOR = 0.2;
    private static final double FALLS_CELLS = 8;
    private static final double SPLASH_CELLS = 0.75;
    private static final double SPLASH_FOR = 0.16;
    /** How dark its shadow on the ground is as it lands, of 255. */
    private static final int SHADOW_ALPHA = 150;
    static final double LAMP_UP = 0.86;
    /** How far a lamp's flame glows, beside how wide it is. */
    static final double FLAME_GLOWS = 2.8;
    private static final int LIFTED = 34;
    /** Along half the chasm: how many bends, how wide it opens in the middle and how far aside it strays, in cells. */
    private static final int CHASM_BENDS = 21;
    private static final double CHASM_WIDE = 2.3;
    private static final double CHASM_STRAYS = 0.42;
    /** When the chasm has run its length, starts to close and is closed, as shares of its time. */
    private static final double CHASM_RUNS = 0.16;
    private static final double CHASM_CLOSES = 0.55;
    private static final Color TURF = new Color(0x6F8F45);
    private static final Color DEPTH = BossLooks.of(EnemyLook.LANDSLIDE).dark();

    private LandslideArt() {
    }

    static void paintOf(Graphics2D g2, LandslideBossDraw draw, int scale) {
        switch (draw) {
            case LandslideLandDraw land -> LandslideLandArt.paint(g2, land, scale);
            case LandslideDraw slide -> paint(g2, slide, scale);
            case LandslideRocksDraw rocks -> paintRocks(g2, rocks, scale);
            case LandslideLinkDraw link -> paintLink(g2, link);
            case LandslideStarsDraw stars -> LandslideEndArt.paintStars(g2, stars, scale);
            case LandslideMountainDraw mountain -> LandslideEndArt.paintMountain(g2, mountain, scale);
            case LandslideForestDraw forest -> LandslideEndArt.paintForest(g2, forest, scale);
            case LandslideLampsDraw lamps -> paintLamps(g2, lamps, scale);
        }
    }

    private static void paint(Graphics2D g2, LandslideDraw draw, int scale) {
        switch (draw.piece()) {
            case CRACKS -> cracks(g2, draw);
            case LIFTED -> lifted(g2, draw);
            case CHASM -> chasm(g2, draw, scale);
            case DUST -> dust(g2, draw.x(), draw.y(), draw.reach(), draw.share(), draw.seed());
            case BURST -> burst(g2, draw);
            case RUBBLE -> rubble(g2, draw);
            case CAIRN -> cairn(g2, draw);
        }
    }

    private static void cracks(Graphics2D g2, LandslideDraw draw) {
        Color light = BossArt.lightOf(EnemyLook.LANDSLIDE, true);
        double t = draw.share();
        double r = draw.reach();
        Glows.paint(g2, draw.x(), draw.y() - r * 0.5, r * (0.6 + t), light, 0.7 * t * t);
        for (int i = 0; i < CRACKS.size(); i++) {
            Path2D.Double crack = crack(draw, CRACKS.get(i), i, Easing.out(t));
            g2.setColor(EnemyEffects.faded(light, 0.3 + 0.7 * t));
            g2.fill(crack);
        }
        for (int i = 0; i < CRUMBS; i++) {
            double fell = (t * 4 + Noise.of(draw.seed() + i)) % 1;
            double x = draw.x() + (Noise.of(draw.seed() + i + 40) - 0.5) * r * 2.4;
            rock(g2, x, draw.y() + r * (-1.3 + 1.8 * fell * fell), r * 0.1 * (0.6 + Noise.of(i)), i, t);
        }
    }

    /** A jagged wedge of light that runs the course of {@code crack}, widest in its middle, {@code open} of the way along. */
    private static Path2D.Double crack(LandslideDraw draw, Crack crack, int number, double open) {
        double r = draw.reach();
        Line2D course = crack.course();
        double[][] corners = new double[CRACK_BENDS * 2][];
        for (int k = 0; k < CRACK_BENDS; k++) {
            double on = open * k / (CRACK_BENDS - 1);
            double jag = (Noise.of(draw.seed() + number * 13 + k) - 0.5) * 0.26;
            double wide = Math.sin(Math.PI * k / (CRACK_BENDS - 1)) * crack.wide() * (0.3 + 0.7 * draw.share());
            double x = draw.x() + r * (course.getX1() + (course.getX2() - course.getX1()) * on + jag);
            double y = draw.y() + r * (course.getY1() + (course.getY2() - course.getY1()) * on);
            corners[k] = new double[] {x - wide * r, y};
            corners[corners.length - 1 - k] = new double[] {x + wide * r, y + wide * r * 0.5};
        }
        return FlatShapes.polygon(corners);
    }

    /** Stones that leave the ground all round it, higher and higher. */
    private static void lifted(Graphics2D g2, LandslideDraw draw) {
        for (int i = 0; i < LIFTED; i++) {
            int seed = draw.seed() + i * 9;
            double angle = i * 2.4;
            double out = 0.22 + 0.78 * Math.sqrt((i + 0.5) / LIFTED);
            double up = Easing.clamp01((draw.share() - 0.5 * out) / 0.5);
            if (up > 0) {
                double x = draw.x() + Math.cos(angle) * out * draw.reach();
                double y = draw.y() + Math.sin(angle) * out * draw.reach() * 0.75;
                double r = draw.reach() * (0.024 + 0.055 * sized(i, seed));
                g2.setColor(EnemyEffects.faded(DEPTH, 0.55 * up));
                g2.fill(BossShapes.jagged(x, y, r * (1.5 - 0.6 * up), 5, 0.8));
                rock(g2, x, y - up * up * draw.reach() * (0.14 + 0.2 * Noise.of(seed + 1)), r, seed, Math.min(1, up * 3));
            }
        }
    }

    /** Its turf torn back, its far wall, the dark in it and a seam of light at the bottom. */
    private static void chasm(Graphics2D g2, LandslideDraw draw, int cell) {
        double open = Easing.out(draw.share() / CHASM_RUNS) * (1 - Easing.inOut(CHASM_CLOSES, 1, draw.share()));
        g2.setColor(TURF);
        g2.fill(torn(draw, cell, open, -1, 1, 0.11 * cell * Math.min(1, open * 3)));
        g2.setColor(DEPTH);
        g2.fill(torn(draw, cell, open, -1, 1, 0));
        g2.setColor(SHADE);
        g2.fill(torn(draw, cell, open, -1, -0.45, 0));
        Color light = BossArt.lightOf(EnemyLook.LANDSLIDE, false);
        for (int i = -3; i <= 3; i++) {
            double[] at = bend(draw, cell, i * 3, 0);
            Glows.paint(g2, at[0], at[1], cell * 1.5 * open * (1 - Math.abs(i) * 0.15), light, 0.3 * open);
        }
        g2.setColor(light);
        g2.fill(torn(draw, cell, open, 0.1, 0.2, 0));
        for (int i = 2 - CHASM_BENDS; i < CHASM_BENDS - 1; i++) {
            double side = i % 2 == 0 ? 1 : -1;
            double[] at = bend(draw, cell, i, side * (wide(draw, cell, i, open) + 0.2 * cell));
            if (wide(draw, cell, i, open) > 0.08 * cell) {
                rock(g2, at[0], at[1], cell * (0.12 + 0.26 * sized(i + CHASM_BENDS, draw.seed() + i + 90)), draw.seed() + i + 60, Math.min(1, open * 2));
            }
        }
    }

    /** What of the chasm lies from {@code from} to {@code to} across it, -1 being one edge and 1 the other, {@code rim} wider. */
    private static Path2D.Double torn(LandslideDraw draw, int cell, double open, double from, double to, double rim) {
        double[][] corners = new double[CHASM_BENDS * 4 + 2][];
        for (int k = 0; k <= CHASM_BENDS * 2; k++) {
            int bend = k - CHASM_BENDS;
            double wide = wide(draw, cell, bend, open);
            double edge = wide > 0 ? rim : 0;
            corners[k] = bend(draw, cell, bend, wide * from - edge);
            corners[corners.length - 1 - k] = bend(draw, cell, bend, wide * to + edge);
        }
        return FlatShapes.polygon(corners);
    }

    private static double wide(LandslideDraw draw, int cell, int bend, double open) {
        double along = Math.abs(bend) / (double) CHASM_BENDS;
        double run = Easing.out(draw.share() / CHASM_RUNS);
        if (along >= run) {
            return 0;
        }
        return CHASM_WIDE * cell * open * Math.pow(1 - along / run, 0.6) * (0.35 + 0.65 * Noise.of(draw.seed() + bend + 30)) * 0.5
                * (bend == 0 ? 1.5 : 1);
    }

    /** Where it is at {@code bend}, {@code aside} of its middle. */
    private static double[] bend(LandslideDraw draw, int cell, int bend, double aside) {
        double along = bend * draw.reach() / CHASM_BENDS;
        double off = aside + (bend == 0 ? 0 : (Noise.of(draw.seed() + bend) - 0.5) * 2 * CHASM_STRAYS * cell);
        double cos = Math.cos(draw.headingRadians());
        double sin = Math.sin(draw.headingRadians());
        return new double[] {draw.x() + cos * along - sin * off, draw.y() + sin * along + cos * off};
    }

    /** Boulders thrown out round it, bouncing once where they land and sunk by the end. */
    private static void burst(Graphics2D g2, LandslideDraw draw) {
        for (int i = 0; i < BOULDERS; i++) {
            int seed = draw.seed() + i * 5;
            double angle = (i + 0.8 * Noise.of(seed)) * EnemyEffects.TAU / BOULDERS;
            double flown = draw.share() / LANDS;
            double first = Easing.clamp01(flown);
            double bounce = Easing.clamp01((flown - 1) / 0.5);
            double far = draw.reach() * (0.4 + 0.6 * Noise.of(seed + 1)) * (0.8 * first + 0.2 * Easing.out(bounce));
            double up = draw.reach() * ((0.3 + 0.4 * Noise.of(seed + 2)) * 4 * first * (1 - first) + 0.07 * 4 * bounce * (1 - bounce));
            double r = draw.reach() * (0.032 + 0.07 * sized(i, seed + 3)) * (1 - Easing.inOut(0.65, 1, draw.share()));
            double x = draw.x() + Math.cos(angle) * far;
            double y = draw.y() + Math.sin(angle) * far * 0.75 - up;
            AffineTransform board = g2.getTransform();
            g2.rotate((Noise.of(seed + 4) - 0.5) * 7 * (1 - first), x, y);
            rock(g2, x, y, r, seed, 1);
            g2.setTransform(board);
        }
    }

    /** Broad flat shreds rolled out {@code reach} round ({@code x, y}), thinner as they go. */
    private static void dust(Graphics2D g2, double x, double y, double reach, double share, int seed) {
        double out = Easing.out(share);
        double left = (1 - share) * (1 - share);
        for (int ring = 0; ring < 2; ring++) {
            double far = reach * out * (ring == 0 ? 1 : 0.62);
            g2.setColor(EnemyEffects.faded(DUST, (ring == 0 ? 0.4 : 0.28) * left));
            for (int i = 0; i < DUST_POINTS; i++) {
                int own = seed + ring * 31 + i;
                double angle = (i + Noise.of(own)) * EnemyEffects.TAU / DUST_POINTS;
                double at = far * (0.75 + 0.3 * Noise.of(own + 7));
                double wide = EnemyEffects.TAU / DUST_POINTS * (0.35 + 0.4 * Noise.of(own + 3));
                double thick = at * 0.28 * (1 - 0.7 * share);
                g2.fill(FlatShapes.polygon(out(x, y, angle - wide, at), out(x, y, angle, at + thick * 0.5), out(x, y, angle + wide, at),
                        out(x, y, angle + wide * 0.3, at - thick * 0.6), out(x, y, angle - wide * 0.4, at - thick * 0.5)));
            }
        }
    }

    private static double[] out(double x, double y, double angle, double far) {
        return new double[] {x + Math.cos(angle) * far, y + Math.sin(angle) * far * 0.75};
    }

    private static void rubble(Graphics2D g2, LandslideDraw draw) {
        for (int i = 0; i < RUBBLE; i++) {
            double angle = i * 2.4;
            double far = draw.reach() * Math.sqrt((i + 0.5) / RUBBLE) * Easing.out(draw.share());
            rock(g2, draw.x() + Math.cos(angle) * far, draw.y() + Math.sin(angle) * far * 0.7,
                    draw.reach() * (0.1 + 0.13 * Noise.of(draw.seed() + i)), draw.seed() + i, 0.85 * draw.share());
        }
    }

    /** Four stones, each set on the one below it in turn. */
    private static void cairn(Graphics2D g2, LandslideDraw draw) {
        double r = draw.reach();
        double up = 0;
        for (int i = 0; i < 4; i++) {
            double set = Easing.clamp01(draw.share() * 4 - i);
            double size = r * (0.5 - 0.1 * i);
            if (set > 0) {
                slab(g2, draw.x() + (Noise.of(draw.seed() + i) - 0.5) * size * 0.35, draw.y() - up - (1 - set * set) * r * 1.2, size,
                        draw.seed() + i, Math.min(1, set * 2));
            }
            up += size * 0.92;
        }
    }

    static void paintRocks(Graphics2D g2, LandslideRocksDraw rocks, int scale) {
        double across = Math.hypot(rocks.width(), rocks.height()) * 0.75;
        for (int i = 0; i < LandslideRocksDraw.ROCKS; i++) {
            int seed = rocks.seed() + i * 17;
            double x = rocks.width() * (0.04 + 0.92 * Noise.of(seed + 1));
            double y = rocks.height() * (0.06 + 0.9 * Noise.of(seed + 2));
            double lets = Math.min(0.62, 0.55 * Math.hypot(x - rocks.fromX(), y - rocks.fromY()) / across + 0.1 * Noise.of(seed + 3));
            double fell = (rocks.share() - lets) / FALLS_FOR;
            double size = scale * (0.15 + 0.32 * sized(i, seed + 4));
            if (rocks.inAir()) {
                falling(g2, rocks, new Rock(x, y, size), fell, seed, scale);
            } else {
                lying(g2, rocks, new Rock(x, y, size), fell, seed, scale);
            }
        }
    }

    /** One on its way down, its tail above it. */
    private static void falling(Graphics2D g2, LandslideRocksDraw rocks, Rock at, double fell, int seed, int scale) {
        if (fell <= 0 || fell >= 1) {
            return;
        }
        double up = FALLS_CELLS * scale * (1 - fell * fell);
        double tail = scale * 2.2 * fell;
        g2.setColor(EnemyEffects.faded(DUST, 0.3 * fell));
        g2.fill(FlatShapes.polygon(new double[] {at.x() - at.size() * 0.7, at.y() - up}, new double[] {at.x(), at.y() - up - tail},
                new double[] {at.x() + at.size() * 0.7, at.y() - up}));
        AffineTransform board = g2.getTransform();
        g2.rotate((1 - fell) * (Noise.of(seed) - 0.5) * 6, at.x(), at.y() - up);
        rock(g2, at.x(), at.y() - up, at.size(), seed, Math.min(1, fell * 3));
        g2.setTransform(board);
    }

    /** What of one is on the ground: its shadow before it lands, then itself, its dust thrown out. */
    private static void lying(Graphics2D g2, LandslideRocksDraw rocks, Rock at, double fell, int seed, int scale) {
        if (fell <= 0) {
            return;
        }
        if (fell < 1) {
            g2.setColor(new Color(0, 0, 0, (int) (SHADOW_ALPHA * fell)));
            g2.fill(BossShapes.jagged(at.x(), at.y() + at.size() * 0.3, at.size() * (1.8 - 0.6 * fell), 5, 0.8));
            return;
        }
        double splash = (fell - 1) * FALLS_FOR / SPLASH_FOR;
        if (splash < 1) {
            dust(g2, at.x(), at.y(), scale * SPLASH_CELLS * (1 + at.size() / scale), splash, seed);
        }
        rock(g2, at.x(), at.y(), at.size() * (0.6 + 0.4 * rocks.left()), seed, rocks.left());
    }

    /** Slabs of pale stone, one after another, flying from the one to the other. */
    static void paintLink(Graphics2D g2, LandslideLinkDraw link) {
        double dx = link.toX() - link.fromX();
        double dy = link.toY() - link.fromY();
        double head = Easing.inOut(link.share());
        double tail = Math.max(0, head - 0.5);
        double far = Math.max(1, Math.hypot(dx, dy));
        double nx = -dy / far * link.width();
        double ny = dx / far * link.width();
        g2.setColor(EnemyEffects.faded(PALE, 0.4 * (1 - link.share() * 0.6)));
        g2.fill(FlatShapes.polygon(new double[] {link.fromX() + dx * tail, link.fromY() + dy * tail},
                new double[] {link.fromX() + dx * head + nx * 0.5, link.fromY() + dy * head + ny * 0.5},
                new double[] {link.fromX() + dx * head - nx * 0.5, link.fromY() + dy * head - ny * 0.5}));
        for (int i = 0; i < 6; i++) {
            double on = Easing.inOut(link.share() * 1.5 - i * 0.1);
            double aside = (Noise.of(i) - 0.5) * 2 * Math.sin(on * Math.PI);
            if (on > 0 && on < 1) {
                double x = link.fromX() + dx * on + nx * aside;
                double y = link.fromY() + dy * on + ny * aside - Math.sin(on * Math.PI) * link.width();
                double r = link.width() * (0.25 + 0.2 * Noise.of(i + 9));
                g2.setColor(BeingPainter.mix(PALE, STONE, 0.4 * (i % 2)));
                g2.fill(FlatShapes.polygon(new double[] {x - r, y}, new double[] {x - r * 0.3, y - r}, new double[] {x + r, y - r * 0.2},
                        new double[] {x + r * 0.4, y + r * 0.9}));
            }
        }
    }

    static void paintLamps(Graphics2D g2, LandslideLampsDraw lamps, int scale) {
        int last = lamps.lamps().size() - 1;
        for (int i = 0; i <= last; i++) {
            Vec2 at = lamps.lamps().get(i);
            double lit = (i == last ? lamps.lit() : 1) * (1 + 0.06 * Math.sin(lamps.seconds() * 3 + i * 2));
            glow(g2, at.x(), at.y() - scale * 0.2, scale * 1.4, LAMP, 0.18 * lit);
            double size = scale * 0.17;
            glow(g2, at.x(), at.y() - LAMP_UP * scale, size * FLAME_GLOWS, FLAME, 0.45 * lit);
            flame(g2, at.x(), at.y() - LAMP_UP * scale, size, lit);
        }
    }

    /** A glow of one of few sizes, kept at that size: to place it so costs far less than to scale it. */
    static void glow(Graphics2D g2, double x, double y, double radius, Color color, double alpha) {
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.clamp(alpha, 0, 1)));
        Stamps.paint(g2, new StillGlow(color, radius), (float) x, (float) y, radius, g -> Glows.paint(g, 0, 0, radius, color, 1));
        g2.setComposite(composite);
    }

    private record StillGlow(Color color, double radius) {
    }

    static void lamp(Graphics2D g2, double x, double y, double size, double lit) {
        Glows.paint(g2, x, y, size * FLAME_GLOWS, FLAME, Math.min(1, 0.45 * lit));
        flame(g2, x, y, size, lit);
    }

    static void flame(Graphics2D g2, double x, double y, double size, double lit) {
        for (int i = 0; i < 2; i++) {
            double r = size * (i == 0 ? 1 : 0.5) * Math.min(1, lit);
            g2.setColor(i == 0 ? LAMP : FLAME);
            g2.fill(FlatShapes.polygon(new double[] {x - r, y}, new double[] {x, y - r * 1.6}, new double[] {x + r, y},
                    new double[] {x, y + r * 1.2}));
        }
    }

    /** Rock {@code number} of many: one large to four small, 0 to 1. */
    private static double sized(int number, int seed) {
        return number % LARGE_EVERY == 0 ? 0.65 + 0.25 * Noise.of(seed) : 0.1 + 0.32 * Noise.of(seed);
    }

    /**
     * A rock {@code r} to a side, lit from above, some with moss on: one of three outlines, turned its own way and split
     * where its top breaks off into its lit front and its shaded one.
     */
    static void rock(Graphics2D g2, double x, double y, double r, int seed, double alpha) {
        double[][] outline = ROCKS[Math.floorMod(seed / 3 + seed, ROCKS.length)];
        double turned = Noise.of(seed + 5) * EnemyEffects.TAU;
        double cos = Math.cos(turned) * r;
        double sin = Math.sin(turned) * r;
        int sides = outline.length;
        double[][] corners = new double[sides][];
        int left = 0;
        int right = 0;
        int foot = 0;
        for (int i = 0; i < sides; i++) {
            double[] corner = outline[i];
            corners[i] = new double[] {x + corner[0] * cos - corner[1] * sin, y + (corner[0] * sin + corner[1] * cos) * ROCK_FLAT};
            left = corners[i][0] < corners[left][0] ? i : left;
            right = corners[i][0] > corners[right][0] ? i : right;
            foot = corners[i][1] > corners[foot][1] ? i : foot;
        }
        double[] ridge = {x + (Noise.of(seed + 6) - 0.5) * r * 0.5, y - r * (0.05 + 0.2 * Noise.of(seed + 7))};
        g2.setColor(EnemyEffects.faded(seed % 3 == 0 ? MOSS : LIT, alpha));
        g2.fill(face(corners, left, right, ridge));
        g2.setColor(EnemyEffects.faded(SHADE, alpha));
        g2.fill(face(corners, right, foot, ridge));
        g2.setColor(EnemyEffects.faded(STONE, alpha));
        g2.fill(face(corners, foot, left, ridge));
    }

    /** The face of a rock from corner {@code from} on round to corner {@code to}, and in to where its faces meet. */
    private static Path2D.Double face(double[][] corners, int from, int to, double[] ridge) {
        Path2D.Double face = new Path2D.Double();
        face.moveTo(ridge[0], ridge[1]);
        for (int i = from; i != to; i = (i + 1) % corners.length) {
            face.lineTo(corners[i][0], corners[i][1]);
        }
        face.lineTo(corners[to][0], corners[to][1]);
        face.closePath();
        return face;
    }

    /** A broad stone of a cairn, {@code r} to a side, that lies level and bears the next, some with moss on. */
    private static void slab(Graphics2D g2, double x, double y, double r, int seed, double alpha) {
        double lean = (Noise.of(seed + 5) - 0.5) * r * 0.5;
        double tall = r * (0.75 + 0.35 * Noise.of(seed + 6));
        double[] left = {x - r, y - tall * 0.05};
        double[] top = {x + lean, y - tall};
        double[] right = {x + r * 0.95, y - tall * 0.15};
        double[] middle = {x + lean * 0.6, y - tall * 0.3};
        double[] foot = {x + lean * 0.3, y + tall * 0.6};
        g2.setColor(EnemyEffects.faded(seed % 3 == 0 ? MOSS : LIT, alpha));
        g2.fill(FlatShapes.polygon(left, top, right, middle));
        g2.setColor(EnemyEffects.faded(STONE, alpha));
        g2.fill(FlatShapes.polygon(left, middle, foot, new double[] {x - r * 0.75, y + tall * 0.4}));
        g2.setColor(EnemyEffects.faded(SHADE, alpha));
        g2.fill(FlatShapes.polygon(middle, right, new double[] {x + r * 0.7, y + tall * 0.4}, foot));
    }
}
