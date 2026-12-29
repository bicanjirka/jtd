package td.ui.board;

import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;
import td.ui.render.LoftDraw;
import td.ui.tower.BlastPen;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints the village's bowmen on a roof: a loft of planks with a breast wall of boards and straw, two hooded men behind it who
 * draw and loose, and the village's pennant, which slides down its pole as their time runs out. In cells round the middle of
 * the near edge of the building's cell.
 */
final class LoftArt {

    private static final double FLOOR = -0.6;
    private static final double WALL = 0.24;
    private static final double HALF = 0.5;
    private static final double POLE = 0.47;
    private static final double POLE_TOP = -1.62;
    private static final double PENNANT_LOW = -1.02;
    private static final double PENNANT_TALL = 0.27;
    /** The share of their coming after which the men climb up, the loft standing. */
    private static final double MEN_FROM = 0.35;
    /** How far below his place a man starts: his hood under the floor, so that no part of him shows as the wall is gone. */
    private static final double CLIMB = 0.8;
    private static final double HEAD = 0.125;
    private static final double SHOULDER = -LoftDraw.BOW_HIGH;
    /** A bow: half its height, how far its middle stands ahead of its tips, how far the arm holds it out, how far it is drawn. */
    private static final double BOW_HALF = 0.29;
    private static final double BOW_DEEP = 0.13;
    private static final double ARM = 0.22;
    private static final double DRAW = 0.17;

    private LoftArt() {
    }

    static void paint(Graphics2D g2, LoftDraw loft) {
        if (loft.up() <= 0) {
            return;
        }
        BlastPen.round(g2, loft.x(), loft.y(), loft.cell(), pen -> {
            double built = Easing.out(loft.up() / 0.6);
            pole(pen, loft, built);
            struts(pen, built);
            Shape clip = pen.g().getClip();
            pen.g().clip(new Rectangle2D.Double(-1, FLOOR - 2, 2, 2));
            double climbed = Easing.out((loft.up() - MEN_FROM) / (1 - MEN_FROM));
            for (int i = 0; i < loft.bowmen().size(); i++) {
                man(pen, LoftDraw.aside(i), (1 - climbed) * CLIMB, loft.bowmen().get(i), loft.seconds() + i * 1.7);
            }
            pen.g().setClip(clip);
            wall(pen, built);
        });
    }

    private static void pole(BlastPen pen, LoftDraw loft, double built) {
        double top = FLOOR + (POLE_TOP - FLOOR) * built;
        pen.fill(new Rectangle2D.Double(POLE - 0.025, top, 0.05, FLOOR - top), EffectLook.LOFT_WOOD_SHADE, 1);
        pen.fill(new Rectangle2D.Double(POLE - 0.025, top, 0.022, FLOOR - top), EffectLook.LOFT_WOOD_LIT, 1);
        double at = Math.max(top + 0.04, PENNANT_LOW + (POLE_TOP + 0.04 - PENNANT_LOW) * loft.left());
        double tall = PENNANT_TALL * built;
        double wave = loft.seconds() * 4;
        double out = Math.min(1, 2 * built);
        Path2D.Double cloth = pennant(at, tall, wave, out);
        pen.fill(cloth, EffectLook.PENNANT, 1);
        pen.fill(pennant(at + tall * 0.55, tall * 0.45, wave, 0.96 * out), EffectLook.PENNANT_SHADE, 1);
    }

    /** The pennant streaming east off its pole, clear of the men, swallow-tailed. */
    private static Path2D.Double pennant(double top, double tall, double wave, double longer) {
        double end = POLE + 0.56 * longer;
        double middle = POLE + 0.3 * longer;
        double rise = 0.05 * Math.sin(wave);
        double tip = 0.06 * Math.sin(wave - 1.4);
        Path2D.Double p = new Path2D.Double();
        p.moveTo(POLE, top);
        p.quadTo(middle, top + rise, end, top + tip + tall * 0.06);
        p.lineTo(end - 0.15 * longer, top + tall * 0.5 + tip);
        p.lineTo(end, top + tall * 0.94 + tip);
        p.quadTo(middle, top + tall + rise, POLE, top + tall);
        p.closePath();
        return p;
    }

    private static void struts(BlastPen pen, double built) {
        double low = FLOOR + 0.3 * built;
        for (int side = -1; side <= 1; side += 2) {
            pen.fill(FlatShapes.polygon(new double[] {side * (HALF - 0.02), FLOOR}, new double[] {side * (HALF - 0.12), FLOOR},
                    new double[] {side * 0.3, low}, new double[] {side * 0.36, low}), EffectLook.LOFT_WOOD_SHADE, 1);
        }
    }

    /** The breast wall: boards of unlike height nailed to a rail, a bundle of straw stuffed in between them. */
    private static void wall(BlastPen pen, double built) {
        double tall = WALL * built;
        pen.fill(new Rectangle2D.Double(-HALF, FLOOR - 0.02 * built, 2 * HALF, 0.09 * built), EffectLook.LOFT_WOOD_SHADE, 1);
        double[][] boards = {{-0.5, 0.18, 1}, {-0.31, 0.17, 0.82}, {0.13, 0.18, 0.9}, {0.32, 0.18, 1.04}};
        pen.fill(new Rectangle2D.Double(-0.15, FLOOR - tall * 0.86, 0.3, tall * 0.86), EffectLook.LOFT_STRAW_SHADE, 1);
        pen.fill(FlatShapes.polygon(new double[] {-0.15, FLOOR - tall * 0.35}, new double[] {-0.17, FLOOR - tall * 1.02},
                new double[] {-0.07, FLOOR - tall * 0.9}, new double[] {0, FLOOR - tall * 1.08}, new double[] {0.07, FLOOR - tall * 0.9},
                new double[] {0.16, FLOOR - tall}, new double[] {0.14, FLOOR - tall * 0.35}), EffectLook.LOFT_STRAW, 1);
        for (double[] board : boards) {
            double top = FLOOR - tall * board[2];
            pen.fill(new Rectangle2D.Double(board[0], top, board[1], FLOOR - top), EffectLook.LOFT_WOOD, 1);
            pen.fill(new Rectangle2D.Double(board[0], top, board[1] - 0.02, 0.05 * built), EffectLook.LOFT_WOOD_LIT, 1);
            pen.fill(new Rectangle2D.Double(board[0] + board[1] - 0.025, top, 0.025, FLOOR - top), EffectLook.LOFT_WOOD_SHADE, 1);
        }
        pen.fill(new Rectangle2D.Double(-HALF - 0.02, FLOOR - tall * 0.42, 2 * HALF + 0.04, 0.055 * built), EffectLook.LOFT_WOOD_LIT, 1);
    }

    /** A man standing {@code x} aside and {@code lower} than he stands at last. */
    private static void man(BlastPen pen, double x, double lower, LoftDraw.Bowman bowman, double seconds) {
        AffineTransform kept = pen.g().getTransform();
        double breath = 0.008 * Math.sin(seconds * 2.6);
        pen.g().translate(x, lower + breath);
        double side = Math.cos(bowman.aim()) >= 0 ? 1 : -1;
        pen.g().scale(side, 1);
        double aim = side > 0 ? bowman.aim() : Math.PI - bowman.aim();
        pen.fill(FlatShapes.polygon(new double[] {-0.15, FLOOR}, new double[] {-0.13, SHOULDER - 0.02}, new double[] {-0.04, SHOULDER - 0.08},
                new double[] {0.08, SHOULDER - 0.05}, new double[] {0.14, FLOOR}), EffectLook.BOWMAN_JERKIN, 1);
        pen.fill(FlatShapes.polygon(new double[] {-0.15, FLOOR}, new double[] {-0.13, SHOULDER - 0.02}, new double[] {-0.05, SHOULDER},
                new double[] {-0.03, FLOOR}), EffectLook.BOWMAN_JERKIN_SHADE, 1);
        head(pen);
        bow(pen, aim, bowman, lower < 0.1);
        pen.g().setTransform(kept);
    }

    private static void head(BlastPen pen) {
        double y = SHOULDER - 0.15;
        Path2D.Double hood = new Path2D.Double();
        hood.moveTo(0.1, y - 0.1);
        hood.curveTo(0.02, y - 0.2, -0.1, y - 0.19, -0.24, y - 0.12);
        hood.curveTo(-0.17, y - 0.06, -0.16, y + 0.02, -0.15, y + 0.12);
        hood.quadTo(0, y + 0.2, 0.09, y + 0.11);
        hood.closePath();
        pen.fill(hood, EffectLook.BOWMAN_HOOD_SHADE, 1);
        Path2D.Double lit = new Path2D.Double();
        lit.moveTo(0.1, y - 0.1);
        lit.curveTo(0.02, y - 0.2, -0.1, y - 0.19, -0.24, y - 0.12);
        lit.curveTo(-0.12, y - 0.1, -0.06, y - 0.05, -0.05, y + 0.04);
        lit.closePath();
        pen.fill(lit, EffectLook.BOWMAN_HOOD, 1);
        pen.fill(BlastPen.circle(0.035, y + 0.005, HEAD * 0.82), EffectLook.BOWMAN_FACE, 1);
        pen.fill(BlastPen.circle(0.02, y, 0.018), EffectLook.BOWMAN_EYE, 1);
        pen.fill(BlastPen.circle(0.088, y, 0.018), EffectLook.BOWMAN_EYE, 1);
    }

    /** His bow at {@code aim}, with an arrow on it only while he {@code stands}: he climbs without one. */
    private static void bow(BlastPen pen, double aim, LoftDraw.Bowman bowman, boolean stands) {
        AffineTransform man = pen.g().getTransform();
        pen.g().translate(0.02, SHOULDER + 0.03);
        pen.g().rotate(aim);
        double back = ARM - BOW_DEEP - DRAW * bowman.drawn();
        double bent = BOW_HALF * (1 - 0.14 * bowman.drawn());
        double tips = ARM - BOW_DEEP - 0.04 * bowman.drawn();
        pen.g().setStroke(new BasicStroke(0.018f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double string = new Path2D.Double();
        string.moveTo(tips, -bent);
        string.lineTo(back, 0);
        string.lineTo(tips, bent);
        pen.g().setColor(EffectLooks.color(EffectLook.BOW_STRING));
        pen.g().draw(string);
        if (bowman.nocked() && stands) {
            pen.g().setStroke(new BasicStroke(0.03f));
            pen.g().setColor(EffectLooks.color(EffectLook.ARROW_SHAFT));
            pen.g().draw(new Line2D.Double(back, 0, back + 0.4, 0));
            pen.fill(FlatShapes.polygon(new double[] {back + 0.49, 0}, new double[] {back + 0.38, -0.04}, new double[] {back + 0.38, 0.04}), EffectLook.ARROW_HEAD, 1);
        }
        pen.g().setStroke(new BasicStroke(0.075f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        pen.g().setColor(EffectLooks.color(EffectLook.BOWMAN_JERKIN));
        pen.g().draw(new Line2D.Double(0, 0, ARM - 0.01, 0));
        pen.g().setStroke(new BasicStroke(0.055f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double wood = new Path2D.Double();
        wood.moveTo(tips, -bent);
        wood.quadTo(ARM + BOW_DEEP * 0.9, 0, tips, bent);
        pen.g().setColor(EffectLooks.color(EffectLook.BOW_WOOD));
        pen.g().draw(wood);
        pen.fill(BlastPen.circle(ARM, 0, 0.038), EffectLook.BOWMAN_FACE, 1);
        pen.g().setTransform(man);
    }
}
