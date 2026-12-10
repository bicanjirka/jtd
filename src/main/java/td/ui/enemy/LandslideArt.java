package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.render.EnemyLook;
import td.ui.render.LandslideBossDraw;
import td.ui.render.LandslideDraw;
import td.ui.render.LandslideLampsDraw;
import td.ui.render.LandslideLandDraw;
import td.ui.render.LandslideLinkDraw;
import td.ui.render.LandslideRocksDraw;
import td.ui.render.LandslideStarsDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/** Paints what the Landslide's stone does: cracks, bursts, rains down, and stands in cairns with a lamp on each. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LandslideArt {

    private static final Color SHADE = new Color(0x57534F);
    private static final Color STONE = new Color(0x7B766D);
    private static final Color LIT = new Color(0xA39B88);
    private static final Color MOSS = new Color(0x7DA64A);
    private static final Color DUST = new Color(0xB4AA96);
    private static final Color PALE = new Color(0xE4ECEE);
    private static final Color LAMP = new Color(0xFFC23C);
    private static final Color FLAME = new Color(0xFFF2C4);
    private static final int CRUMBS = 14;
    /** Where each runs from and to, in body radii, and how wide it opens: the first parts the body, the rest leave it. */
    private static final double[][] CRACKS = {{0.1, -2, -0.05, 0.35, 0.13}, {0, -1.1, 0.85, -0.2, 0.06}, {0, -0.9, -0.9, -0.1, 0.06}, {0, -0.5, 0.5, 0.5, 0.04}};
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
    private static final double LAMP_UP = 0.86;
    /** Where each lamp goes up to, as a share of the board, and when all are up, all are joined, and they start to go. */
    private static final double[][] STARS = {{0.08, 0.74}, {0.24, 0.4}, {0.34, 0.52}, {0.52, 0.13}, {0.63, 0.4}, {0.72, 0.3}, {0.92, 0.74}, {0.5, 0.82}};
    private static final double RISEN = 0.3;
    private static final double JOINED = 0.62;
    private static final double GO_OUT = 0.88;

    private LandslideArt() {
    }

    static void paintOf(Graphics2D g2, LandslideBossDraw draw) {
        switch (draw) {
            case LandslideLandDraw land -> LandslideLandArt.paint(g2, land);
            case LandslideDraw slide -> paint(g2, slide);
            case LandslideRocksDraw rocks -> paintRocks(g2, rocks);
            case LandslideLinkDraw link -> paintLink(g2, link);
            case LandslideStarsDraw stars -> paintStars(g2, stars);
            case LandslideLampsDraw lamps -> paintLamps(g2, lamps);
        }
    }

    static void paint(Graphics2D g2, LandslideDraw draw) {
        switch (draw.piece()) {
            case CRACKS -> cracks(g2, draw);
            case DUST -> dust(g2, draw);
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
        for (int i = 0; i < CRACKS.length; i++) {
            Path2D.Double crack = crack(draw, CRACKS[i], i, Easing.out(t));
            g2.setColor(EnemyEffects.faded(light, 0.3 + 0.7 * t));
            g2.fill(crack);
        }
        for (int i = 0; i < CRUMBS; i++) {
            double fell = (t * 4 + BossShapes.noise(draw.seed() + i)) % 1;
            double x = draw.x() + (BossShapes.noise(draw.seed() + i + 40) - 0.5) * r * 2.4;
            rock(g2, x, draw.y() + r * (-1.3 + 1.8 * fell * fell), r * 0.1 * (0.6 + BossShapes.noise(i)), i, t);
        }
    }

    /** A jagged wedge of light that runs {@code course}, widest in its middle, {@code open} of the way along. */
    private static Path2D.Double crack(LandslideDraw draw, double[] course, int number, double open) {
        double r = draw.reach();
        double[][] corners = new double[CRACK_BENDS * 2][];
        for (int k = 0; k < CRACK_BENDS; k++) {
            double on = open * k / (CRACK_BENDS - 1);
            double jag = (BossShapes.noise(draw.seed() + number * 13 + k) - 0.5) * 0.26;
            double wide = Math.sin(Math.PI * k / (CRACK_BENDS - 1)) * course[4] * (0.3 + 0.7 * draw.share());
            double x = draw.x() + r * (course[0] + (course[2] - course[0]) * on + jag);
            double y = draw.y() + r * (course[1] + (course[3] - course[1]) * on);
            corners[k] = new double[] {x - wide * r, y};
            corners[corners.length - 1 - k] = new double[] {x + wide * r, y + wide * r * 0.5};
        }
        return BossShapes.polygon(corners);
    }

    /** Boulders thrown out round it, bouncing once where they land and sunk by the end. */
    private static void burst(Graphics2D g2, LandslideDraw draw) {
        for (int i = 0; i < BOULDERS; i++) {
            int seed = draw.seed() + i * 5;
            double angle = (i + 0.8 * BossShapes.noise(seed)) * EnemyEffects.TAU / BOULDERS;
            double flown = draw.share() / LANDS;
            double first = Easing.clamp01(flown);
            double bounce = Easing.clamp01((flown - 1) / 0.5);
            double far = draw.reach() * (0.4 + 0.6 * BossShapes.noise(seed + 1)) * (0.8 * first + 0.2 * Easing.out(bounce));
            double up = draw.reach() * ((0.3 + 0.4 * BossShapes.noise(seed + 2)) * 4 * first * (1 - first) + 0.07 * 4 * bounce * (1 - bounce));
            double r = draw.reach() * (0.035 + 0.06 * BossShapes.noise(seed + 3)) * (1 - Easing.inOut(0.65, 1, draw.share()));
            double x = draw.x() + Math.cos(angle) * far;
            double y = draw.y() + Math.sin(angle) * far * 0.75 - up;
            AffineTransform board = g2.getTransform();
            g2.rotate((BossShapes.noise(seed + 4) - 0.5) * 7 * (1 - first), x, y);
            rock(g2, x, y, r, seed, 1);
            g2.setTransform(board);
        }
    }

    /** Broad flat shreds, thinner as they go. */
    private static void dust(Graphics2D g2, LandslideDraw draw) {
        double out = Easing.out(draw.share());
        double left = (1 - draw.share()) * (1 - draw.share());
        for (int ring = 0; ring < 2; ring++) {
            double far = draw.reach() * out * (ring == 0 ? 1 : 0.62);
            for (int i = 0; i < DUST_POINTS; i++) {
                int seed = draw.seed() + ring * 31 + i;
                double angle = (i + BossShapes.noise(seed)) * EnemyEffects.TAU / DUST_POINTS;
                double at = far * (0.75 + 0.3 * BossShapes.noise(seed + 7));
                double wide = EnemyEffects.TAU / DUST_POINTS * (0.35 + 0.4 * BossShapes.noise(seed + 3));
                double thick = at * 0.28 * (1 - 0.7 * draw.share());
                g2.setColor(EnemyEffects.faded(DUST, (ring == 0 ? 0.4 : 0.28) * left));
                g2.fill(BossShapes.polygon(out(draw, angle - wide, at), out(draw, angle, at + thick * 0.5), out(draw, angle + wide, at),
                        out(draw, angle + wide * 0.3, at - thick * 0.6), out(draw, angle - wide * 0.4, at - thick * 0.5)));
            }
        }
    }

    private static double[] out(LandslideDraw draw, double angle, double far) {
        return new double[] {draw.x() + Math.cos(angle) * far, draw.y() + Math.sin(angle) * far * 0.75};
    }

    private static void rubble(Graphics2D g2, LandslideDraw draw) {
        for (int i = 0; i < RUBBLE; i++) {
            double angle = i * 2.4;
            double far = draw.reach() * Math.sqrt((i + 0.5) / RUBBLE) * Easing.out(draw.share());
            rock(g2, draw.x() + Math.cos(angle) * far, draw.y() + Math.sin(angle) * far * 0.7,
                    draw.reach() * (0.1 + 0.13 * BossShapes.noise(draw.seed() + i)), draw.seed() + i, 0.85 * draw.share());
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
                rock(g2, draw.x() + (BossShapes.noise(draw.seed() + i) - 0.5) * size * 0.35, draw.y() - up - (1 - set * set) * r * 1.2, size,
                        draw.seed() + i, Math.min(1, set * 2));
            }
            up += size * 0.92;
        }
    }

    static void paintRocks(Graphics2D g2, LandslideRocksDraw rocks) {
        double across = Math.hypot(rocks.width(), rocks.height()) * 0.75;
        for (int i = 0; i < rocks.count(); i++) {
            int seed = rocks.seed() + i * 17;
            double x = rocks.width() * (0.04 + 0.92 * BossShapes.noise(seed + 1));
            double y = rocks.height() * (0.06 + 0.9 * BossShapes.noise(seed + 2));
            double lets = Math.min(0.62, 0.55 * Math.hypot(x - rocks.fromX(), y - rocks.fromY()) / across + 0.1 * BossShapes.noise(seed + 3));
            double fell = (rocks.share() - lets) / FALLS_FOR;
            double size = rocks.cell() * (0.16 + 0.26 * BossShapes.noise(seed + 4));
            if (rocks.inAir()) {
                falling(g2, rocks, new double[] {x, y, size}, fell, seed);
            } else {
                lying(g2, rocks, new double[] {x, y, size}, fell, seed);
            }
        }
    }

    /** One on its way down, its tail above it: where it lands and its size. */
    private static void falling(Graphics2D g2, LandslideRocksDraw rocks, double[] at, double fell, int seed) {
        if (fell <= 0 || fell >= 1) {
            return;
        }
        double up = FALLS_CELLS * rocks.cell() * (1 - fell * fell);
        double tail = rocks.cell() * 2.2 * fell;
        g2.setColor(EnemyEffects.faded(DUST, 0.3 * fell));
        g2.fill(BossShapes.polygon(new double[] {at[0] - at[2] * 0.7, at[1] - up}, new double[] {at[0], at[1] - up - tail},
                new double[] {at[0] + at[2] * 0.7, at[1] - up}));
        AffineTransform board = g2.getTransform();
        g2.rotate((1 - fell) * (BossShapes.noise(seed) - 0.5) * 6, at[0], at[1] - up);
        rock(g2, at[0], at[1] - up, at[2], seed, Math.min(1, fell * 3));
        g2.setTransform(board);
    }

    /** What of one is on the ground: its shadow before it lands, then itself, its dust thrown out. */
    private static void lying(Graphics2D g2, LandslideRocksDraw rocks, double[] at, double fell, int seed) {
        if (fell <= 0) {
            return;
        }
        if (fell < 1) {
            g2.setColor(new Color(0, 0, 0, (int) (150 * fell)));
            g2.fill(BossShapes.jagged(at[0], at[1] + at[2] * 0.3, at[2] * (1.8 - 0.6 * fell), 5, 0.8));
            return;
        }
        double splash = (fell - 1) * FALLS_FOR / SPLASH_FOR;
        if (splash < 1) {
            paint(g2, new LandslideDraw(LandslideDraw.Piece.DUST, (float) at[0], (float) at[1],
                    (float) (rocks.cell() * SPLASH_CELLS * (1 + at[2] / rocks.cell())), 0, (float) splash, seed));
        }
        rock(g2, at[0], at[1], at[2] * (0.6 + 0.4 * rocks.left()), seed, rocks.left());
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
        g2.fill(BossShapes.polygon(new double[] {link.fromX() + dx * tail, link.fromY() + dy * tail},
                new double[] {link.fromX() + dx * head + nx * 0.5, link.fromY() + dy * head + ny * 0.5},
                new double[] {link.fromX() + dx * head - nx * 0.5, link.fromY() + dy * head - ny * 0.5}));
        for (int i = 0; i < 6; i++) {
            double on = Easing.inOut(link.share() * 1.5 - i * 0.1);
            double aside = (BossShapes.noise(i) - 0.5) * 2 * Math.sin(on * Math.PI);
            if (on > 0 && on < 1) {
                double x = link.fromX() + dx * on + nx * aside;
                double y = link.fromY() + dy * on + ny * aside - Math.sin(on * Math.PI) * link.width();
                double r = link.width() * (0.25 + 0.2 * BossShapes.noise(i + 9));
                g2.setColor(BeingPainter.mix(PALE, STONE, 0.4 * (i % 2)));
                g2.fill(BossShapes.polygon(new double[] {x - r, y}, new double[] {x - r * 0.3, y - r}, new double[] {x + r, y - r * 0.2},
                        new double[] {x + r * 0.4, y + r * 0.9}));
            }
        }
    }

    static void paintLamps(Graphics2D g2, LandslideLampsDraw lamps) {
        int last = lamps.lamps().size() - 1;
        for (int i = 0; i <= last; i++) {
            Vec2 at = lamps.lamps().get(i);
            double lit = (i == last ? lamps.lit() : 1) * (1 + 0.06 * Math.sin(lamps.seconds() * 3 + i * 2));
            Glows.paint(g2, at.x(), at.y() - lamps.cell() * 0.2, lamps.cell() * 1.4, LAMP, 0.18 * lit);
            lamp(g2, new double[] {at.x(), at.y() - LAMP_UP * lamps.cell()}, lamps.cell() * 0.17, lit);
        }
    }

    /** The lamps fly up into the shape of a mountain, a line runs from each to the next, and they go out. */
    static void paintStars(Graphics2D g2, LandslideStarsDraw stars) {
        double risen = Easing.inOut(0, RISEN, stars.share());
        double left = 1 - Easing.inOut(GO_OUT, 1, stars.share());
        int count = Math.min(STARS.length, stars.lamps().size());
        double[][] at = new double[count][];
        for (int i = 0; i < count; i++) {
            Vec2 from = stars.lamps().get(i);
            double y = from.y() - LAMP_UP * stars.cell();
            at[i] = new double[] {from.x() + (STARS[i][0] * stars.width() - from.x()) * risen, y + (STARS[i][1] * stars.height() - y) * risen};
        }
        double joined = Easing.clamp01((stars.share() - RISEN) / (JOINED - RISEN)) * count;
        Stroke stroke = g2.getStroke();
        for (int i = 0; i < count && i < joined; i++) {
            double[] to = at[(i + 1) % count];
            double got = Easing.clamp01(joined - i);
            Path2D.Double line = new Path2D.Double();
            line.moveTo(at[i][0], at[i][1]);
            line.lineTo(at[i][0] + (to[0] - at[i][0]) * got, at[i][1] + (to[1] - at[i][1]) * got);
            g2.setStroke(new BasicStroke(7f));
            g2.setColor(EnemyEffects.faded(LAMP, 0.2 * left));
            g2.draw(line);
            g2.setStroke(new BasicStroke(1.8f));
            g2.setColor(EnemyEffects.faded(FLAME, 0.9 * left));
            g2.draw(line);
        }
        g2.setStroke(stroke);
        for (int i = 0; i < count; i++) {
            double twinkle = 1 + 0.12 * Math.sin(stars.seconds() * 4 + i * 2.3);
            Glows.paint(g2, at[i][0], at[i][1], stars.cell() * (0.8 + 0.8 * risen) * twinkle, LAMP, 0.5 * left);
            lamp(g2, at[i], stars.cell() * (0.17 + 0.15 * risen) * twinkle, left);
        }
    }

    private static void lamp(Graphics2D g2, double[] at, double size, double lit) {
        Glows.paint(g2, at[0], at[1], size * 2.8, FLAME, Math.min(1, 0.45 * lit));
        for (int i = 0; i < 2; i++) {
            double r = size * (i == 0 ? 1 : 0.5) * Math.min(1, lit);
            g2.setColor(i == 0 ? LAMP : FLAME);
            g2.fill(BossShapes.polygon(new double[] {at[0] - r, at[1]}, new double[] {at[0], at[1] - r * 1.6}, new double[] {at[0] + r, at[1]},
                    new double[] {at[0], at[1] + r * 1.2}));
        }
    }

    /** A rock {@code r} to a side, lit from the left, some with moss on. */
    private static void rock(Graphics2D g2, double x, double y, double r, int seed, double alpha) {
        double lean = (BossShapes.noise(seed + 5) - 0.5) * r * 0.5;
        double tall = r * (0.75 + 0.35 * BossShapes.noise(seed + 6));
        double[] left = {x - r, y - tall * 0.05};
        double[] top = {x + lean, y - tall};
        double[] right = {x + r * 0.95, y - tall * 0.15};
        double[] middle = {x + lean * 0.6, y - tall * 0.3};
        double[] foot = {x + lean * 0.3, y + tall * 0.6};
        g2.setColor(EnemyEffects.faded(seed % 3 == 0 ? MOSS : LIT, alpha));
        g2.fill(BossShapes.polygon(left, top, right, middle));
        g2.setColor(EnemyEffects.faded(STONE, alpha));
        g2.fill(BossShapes.polygon(left, middle, foot, new double[] {x - r * 0.75, y + tall * 0.4}));
        g2.setColor(EnemyEffects.faded(SHADE, alpha));
        g2.fill(BossShapes.polygon(middle, right, new double[] {x + r * 0.7, y + tall * 0.4}, foot));
    }
}
