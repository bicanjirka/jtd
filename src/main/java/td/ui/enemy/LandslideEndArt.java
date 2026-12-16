package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.KeptPictures;
import td.ui.paint.Noise;
import td.ui.paint.Stamps;
import td.ui.paint.StillPicture;
import td.ui.render.EnemyLook;
import td.ui.render.LandslideForestDraw;
import td.ui.render.LandslideMountainDraw;
import td.ui.render.LandslideStarsDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** Paints how the Landslide ends: the mountain it was stands once more and bursts, a wood springs up, and its lamps go up to be stars. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LandslideEndArt {

    /** Where each lamp goes up to, as a share of the board, and when all are up, all are joined, and they start to go. */
    private static final double[][] STARS = {{0.08, 0.74}, {0.24, 0.4}, {0.34, 0.52}, {0.52, 0.13}, {0.63, 0.4}, {0.72, 0.3}, {0.92, 0.74}, {0.5, 0.82}};
    private static final double RISEN = 0.2;
    private static final double JOINED = 0.4;
    private static final double GO_OUT = 0.88;
    /** How wide the soft line between two lamps is, in cells. */
    private static final float SOFT_LINE = 0.21875f;
    /** The mountain's stones, the farthest first: how far aside and how far up the board each stands, how wide and how high, in cells. */
    private static final double[][] STONES = {{-0.1, 0.5, 1.5, 3.9}, {-1.05, 0.35, 1.2, 2.7}, {1.0, 0.35, 1.25, 2.9}, {-1.85, 0.1, 1.0, 1.5},
            {1.8, 0.05, 1.05, 1.35}, {0.15, -0.05, 1.3, 2.1}, {-0.8, -0.3, 1.05, 1.2}, {0.95, -0.35, 1.1, 1.0}};
    private static final double STONE_COMES_FOR = 0.34;
    private static final Color OLD_STONE = new Color(0xC2B99F);
    private static final Color LAND_LIGHT = new Color(0xA9C87C);
    private static final Color FLASH = new Color(0xF4FFE0);
    /** A glow that has stopped rising is kept at sizes this fine a share apart as it twinkles. */
    private static final double TWINKLE_STEPS = 50;
    private static final int RAYS = 22;
    private static final Color EYE = LandslideBeing.EYE;
    private static final Color PINE = LandslideBeing.PINE;
    private static final Color PINE_LIT = new Color(0x66A458);
    /** How far apart the trees stand, in cells, how far the wood spreads in a second and how long one takes to grow. */
    private static final double TREES_CELLS = 0.95;
    private static final double SPREADS_CELLS = 11;
    private static final double GROWS_SECONDS = 0.45;
    /** A tree is kept at sizes this fine a share of a cell apart. */
    private static final double PINE_STEPS_PER_CELL = 64;

    private static final KeptPictures.Part<StillPicture> LINES = KeptPictures.Part.of(_ -> new StillPicture());

    /** What the lines between the lamps are drawn by, once the lamps are up. */
    private record Lines(List<Vec2> lamps, double joined, double left) {
    }

    /** One kept tree: its size in steps and the board's scale. */
    private record PineLook(int sizeStep, int scale) {
    }

    private LandslideEndArt() {
    }

    /** Its stones come out of the cairns, stand up one on another, open their eyes, and burst apart into light. */
    static void paintMountain(Graphics2D g2, LandslideMountainDraw mountain, int scale) {
        Color light = BossArt.lightOf(EnemyLook.LANDSLIDE, true);
        double gone = mountain.burst();
        double awake = Easing.inOut(0.76, 0.86, mountain.built());
        if (gone == 0) {
            Glows.paint(g2, mountain.x(), mountain.y() - scale * 1.4, scale * 3, light, 0.35 * mountain.built() + 0.5 * awake);
        }
        for (int i = 0; i < STONES.length; i++) {
            double came = Easing.inOut((mountain.built() - 0.5 * i / STONES.length) / STONE_COMES_FOR * 1.1);
            if (came > 0) {
                stone(g2, mountain, i, came, awake, scale);
            }
        }
        if (gone == 0) {
            return;
        }
        Glows.paint(g2, mountain.x(), mountain.y() - scale * 1.4, scale * 6 * (0.5 + 0.5 * Easing.out(gone)), FLASH, Math.pow(1 - gone, 3));
        for (int i = 0; i < RAYS; i++) {
            double angle = (i + 0.6 * Noise.of(i)) * EnemyEffects.TAU / RAYS;
            double far = scale * (3 + 5 * Noise.of(i + 20));
            double in = far * Easing.out(gone) * 0.8;
            double out = far * (0.4 + 0.6 * Easing.out(gone));
            g2.setColor(EnemyEffects.faded(FLASH, 0.7 * (1 - gone)));
            g2.fill(FlatShapes.sliver(mountain.x() + Math.cos(angle) * in, mountain.y() - scale * 1.4 + Math.sin(angle) * in, mountain.x() + Math.cos(angle) * out,
                    mountain.y() - scale * 1.4 + Math.sin(angle) * out, scale * 0.22 * (1 - gone)));
        }
    }

    private static void stone(Graphics2D g2, LandslideMountainDraw mountain, int number, double came, double awake, int scale) {
        double[] shape = STONES[number];
        double x = mountain.x() + shape[0] * scale;
        double y = mountain.y() - shape[1] * scale;
        double gone = Easing.out(mountain.burst());
        double size = (0.4 + 0.6 * came) * (1 - 0.55 * gone);
        if (number < mountain.from().size()) {
            Vec2 from = mountain.from().get(number);
            x = from.x() + (x - from.x()) * came;
            y = from.y() + (y - from.y()) * came - Math.sin(came * Math.PI) * scale * 1.6;
        } else {
            y += (1 - came) * scale;
        }
        x += shape[0] * scale * 2.2 * gone;
        y += (shape[1] - shape[3]) * scale * 0.5 * gone;
        double alpha = Math.min(1, came * 3) * (1 - mountain.burst());
        double wide = shape[2] * scale * 0.5 * size;
        double high = shape[3] * scale * size;
        double lean = (Noise.of(number + 3) - 0.5) * wide * 0.5;
        double[] leftFoot = {x - wide, y};
        double[] rightFoot = {x + wide, y - wide * 0.1};
        double[] front = {x + wide * 0.15, y + wide * 0.4};
        double[] leftTop = {x - wide * 0.55 + lean, y - high * 0.86};
        double[] rightTop = {x + wide * 0.55 + lean, y - high * 0.8};
        double[] middle = {x + wide * 0.1 + lean, y - high * 0.7};
        double[] peak = {x + lean, y - high};
        Color stone = BeingPainter.mix(OLD_STONE, LandslideArt.STONE, 0.22 * (number % 3));
        g2.setColor(EnemyEffects.faded(stone, alpha));
        g2.fill(FlatShapes.polygon(leftFoot, leftTop, middle, front));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(stone, LandslideArt.SHADE, 0.62), alpha));
        g2.fill(FlatShapes.polygon(front, middle, rightTop, rightFoot));
        g2.setColor(EnemyEffects.faded(number % 2 == 0 ? BeingPainter.mix(LandslideArt.MOSS, LAND_LIGHT, 0.2) : LAND_LIGHT, alpha));
        g2.fill(FlatShapes.polygon(leftTop, peak, rightTop, middle));
        for (int side = 0; side < 2; side++) {
            double ex = x + wide * (side == 0 ? -0.38 : 0.02) + lean;
            double ey = y - high * 0.5;
            double eye = scale * 0.1 * awake;
            g2.setColor(EnemyEffects.faded(EYE, alpha));
            g2.fill(FlatShapes.polygon(new double[] {ex - eye, ey}, new double[] {ex, ey - eye}, new double[] {ex + eye, ey}, new double[] {ex, ey + eye}));
        }
    }

    /** Trees all over the board, the nearest to where it ended first. */
    static void paintForest(Graphics2D g2, LandslideForestDraw forest, int scale) {
        double apart = TREES_CELLS * scale;
        for (int row = 0; row * apart < forest.height() + apart; row++) {
            for (int i = 0; i * apart < forest.width() + apart; i++) {
                int seed = i * 61 + row * 173;
                double x = (i + 0.9 * (Noise.of(seed) - 0.5) + (row % 2) * 0.5) * apart;
                double y = (row + 0.9 * (Noise.of(seed + 1) - 0.5)) * apart;
                double far = Math.hypot(x - forest.fromX(), y - forest.fromY()) / scale;
                double grown = Easing.out((forest.seconds() - far / SPREADS_CELLS) / GROWS_SECONDS) * Easing.inOut(forest.left() * 1.6 - 0.6 * Noise.of(seed + 2));
                if (grown > 0 && Noise.of(seed + 3) > 0.22) {
                    pine(g2, x, y, (0.3 + 0.28 * Noise.of(seed + 4)) * grown, scale);
                }
            }
        }
    }

    /** A tree whose foot is at {@code x, y}, of {@code cells} of a cell to a unit of it. */
    private static void pine(Graphics2D g2, double x, double y, double cells, int scale) {
        int sizeStep = (int) Math.round(cells * PINE_STEPS_PER_CELL);
        if (sizeStep > 0) {
            double r = sizeStep / PINE_STEPS_PER_CELL * scale;
            Stamps.paint(g2, new PineLook(sizeStep, scale), (float) x, (float) y, -0.62 * r, -2.3 * r, 0.62 * r, 0.16 * r, g -> paintPine(g, r));
        }
    }

    private static void paintPine(Graphics2D g, double r) {
        Path2D.Double lit = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double shaded = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int tier = 0; tier < 2; tier++) {
            double foot = -tier * r * 0.8;
            double half = r * (tier == 0 ? 0.62 : 0.46);
            double top = foot - r * 1.5;
            lit.append(FlatShapes.polygon(new double[] {-half, foot}, new double[] {0, top}, new double[] {half * 0.2, foot + half * 0.25}), false);
            shaded.append(FlatShapes.polygon(new double[] {half * 0.2, foot + half * 0.25}, new double[] {0, top}, new double[] {half, foot}), false);
        }
        g.setColor(PINE_LIT);
        g.fill(lit);
        g.setColor(PINE);
        g.fill(shaded);
    }

    /** The lamps fly up into the shape of a mountain, a line runs from each to the next, and they go out. */
    static void paintStars(Graphics2D g2, LandslideStarsDraw stars, int scale) {
        double risen = Easing.inOut(0, RISEN, stars.share());
        double left = 1 - Easing.inOut(GO_OUT, 1, stars.share());
        int count = Math.min(STARS.length, stars.lamps().size());
        double[][] at = new double[count][];
        for (int i = 0; i < count; i++) {
            Vec2 from = stars.lamps().get(i);
            double y = from.y() - LandslideArt.LAMP_UP * scale;
            at[i] = new double[] {from.x() + (STARS[i][0] * stars.width() - from.x()) * risen, y + (STARS[i][1] * stars.height() - y) * risen};
        }
        double joined = Easing.clamp01((stars.share() - RISEN) / (JOINED - RISEN)) * count;
        if (joined > 0) {
            KeptPictures.current().part(LINES).paint(g2, new Lines(stars.lamps(), joined, left), round(at, SOFT_LINE * scale), g -> paintLines(g, at, joined, left, scale));
        }
        for (int i = 0; i < count; i++) {
            double twinkle = 1 + 0.12 * Math.sin(stars.seconds() * 4 + i * 2.3);
            double size = scale * (0.17 + 0.15 * risen);
            double x = at[i][0];
            double y = at[i][1];
            if (risen < 1) {
                Glows.paint(g2, x, y, scale * (0.8 + 0.8 * risen) * twinkle, LandslideArt.LAMP, 0.5 * left);
                LandslideArt.lamp(g2, x, y, size * twinkle, left);
            } else {
                double stepped = Math.round(twinkle * TWINKLE_STEPS) / TWINKLE_STEPS;
                LandslideArt.glow(g2, x, y, scale * 1.6 * stepped, LandslideArt.LAMP, 0.5 * left);
                LandslideArt.glow(g2, x, y, size * stepped * LandslideArt.FLAME_GLOWS, LandslideArt.FLAME, 0.45 * left);
                LandslideArt.flame(g2, x, y, size * twinkle, left);
            }
        }
    }

    /** The box round {@code points}, {@code out} further each way. */
    private static Rectangle2D round(double[][] points, double out) {
        Rectangle2D box = FlatShapes.polygon(points).getBounds2D();
        return new Rectangle2D.Double(box.getX() - out, box.getY() - out, box.getWidth() + out * 2, box.getHeight() + out * 2);
    }

    /** The lines between the lamps, the first {@code joined} of them, each as strong as is {@code left}. */
    private static void paintLines(Graphics2D g2, double[][] at, double joined, double left, int scale) {
        Stroke stroke = g2.getStroke();
        for (int i = 0; i < at.length && i < joined; i++) {
            double[] to = at[(i + 1) % at.length];
            double got = Easing.clamp01(joined - i);
            Path2D.Double line = new Path2D.Double();
            line.moveTo(at[i][0], at[i][1]);
            line.lineTo(at[i][0] + (to[0] - at[i][0]) * got, at[i][1] + (to[1] - at[i][1]) * got);
            g2.setStroke(new BasicStroke(SOFT_LINE * scale));
            g2.setColor(EnemyEffects.faded(LandslideArt.LAMP, 0.2 * left));
            g2.draw(line);
            g2.setStroke(new BasicStroke(0.05625f * scale));
            g2.setColor(EnemyEffects.faded(LandslideArt.FLAME, 0.9 * left));
            g2.draw(line);
        }
        g2.setStroke(stroke);
    }
}
