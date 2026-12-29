package td.ui.board;

import td.ui.enemy.EnemySprites;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.AmberDraw;
import td.ui.render.AmberTakeDraw;
import td.ui.render.EffectLook;
import td.ui.tower.BlastPen;
import td.ui.tower.BlastShapes;
import td.ui.tower.LobShadow;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Paints a piece of the queen's amber on a lane: a heavy nugget with the light coming through its far side and a gnat shut in
 * it, its foot low in a flat, clear puddle, a hairline as far out as it sticks. The puddle draws in and the nugget melts as
 * its time runs out, and at its end it goes up in threads of warm air. Whoever takes it draws it in to the feet and is run
 * over by it from there up.
 */
final class AmberArt {

    /** The nugget round the middle of its foot, a unit to its side and to its top. */
    private static final double[][] LUMP = {{-0.88, 0.12}, {-1, -0.24}, {-0.94, -0.64}, {-0.7, -0.93}, {-0.36, -1}, {-0.06, -0.94}, {0.16, -0.85},
        {0.42, -0.85}, {0.74, -0.74}, {0.97, -0.5}, {1, -0.12}, {0.62, 0.18}, {-0.3, 0.22}};
    /** Its lit body in it, the light that comes through its far side, and the light on its near one. */
    private static final double[][] LIT = {{-0.82, 0}, {-0.9, -0.26}, {-0.84, -0.6}, {-0.64, -0.84}, {-0.36, -0.9}, {-0.1, -0.83}, {0.16, -0.73},
        {0.42, -0.73}, {0.66, -0.61}, {0.74, -0.42}, {0.62, -0.14}, {0.3, 0.02}, {-0.3, 0.08}};
    private static final double[][] THROUGH = {{0.88, -0.22}, {0.84, 0}, {0.48, 0.12}, {-0.1, 0.15}, {-0.5, 0.1}, {0.1, 0.05}, {0.6, -0.06},
        {0.84, -0.34}};
    private static final double[][] GLOSS = {{-0.8, -0.34}, {-0.77, -0.58}, {-0.6, -0.78}, {-0.34, -0.85}, {-0.4, -0.72}, {-0.6, -0.58}, {-0.67, -0.32}};
    /** In cells: half its width, its height, and how low in the puddle its foot is, whole. */
    private static final double HALF = 0.3;
    private static final double TALL = 0.42;
    private static final double LOW = 0.17;
    /** What of its width and of its height its last moment still has. */
    private static final double SHRUNK = 0.62;
    private static final double MELTED = 0.34;
    /** The puddle: how far out it lies at first against how far it sticks, what of that its last moment has, and how flat it is. */
    private static final double SPREADS = 0.96;
    private static final double DRAWN_IN = 0.42;
    private static final double FLAT = 0.52;
    private static final double HAIRLINE = 0.022;
    /** It falls from this high, in cells, and is down at this share of its coming. */
    private static final double FROM_HIGH = 2.6;
    private static final double DOWN = 0.4;
    private static final int SPLATS = 5;
    private static final int THREADS = 3;
    /** The shares of its time left between which its threads of warm air come: they tell its end, nothing before. */
    private static final double WARMS_FROM = 0.28;
    private static final double WARM = 0.12;

    private AmberArt() {
    }

    static void paint(Graphics2D g2, AmberDraw a) {
        BlastPen.round(g2, a.x(), a.y(), a.cell(), pen -> {
            if (a.lies()) {
                seep(pen, a);
            } else {
                lump(pen, a);
            }
        });
        if (a.lies() && !a.shed() && a.came() < DOWN) {
            LobShadow.paint(g2, a.x(), a.y(), a.cell() * HALF * (0.6 + a.came()), 1);
        }
    }

    /** What of it lies round it, drawing in as its time runs out, and the line as far out as it sticks. */
    private static void seep(BlastPen pen, AmberDraw a) {
        double spread = a.shed() ? Easing.out(0.35 + 0.65 * a.came()) : Easing.out((a.came() - DOWN) / (1 - DOWN));
        double reach = a.reach() / a.cell();
        double seen = spread * (1 - Easing.inOut(0.7, 1, a.gone())) * (1 - Easing.inOut(0, 0.4, a.taken()));
        pen.fill(BlastShapes.ring(new Path2D.Double(BlastPen.circle(0, 0, reach * spread)), BlastPen.circle(0, 0, reach * spread - HAIRLINE)), EffectLook.AMBER_LIT, 0.55 * seen);
        double out = reach * SPREADS * spread * (DRAWN_IN + (1 - DRAWN_IN) * a.left()) * (1 - Easing.inOut(a.gone())) * (1 - Easing.inOut(a.taken()));
        if (out <= 0.02) {
            return;
        }
        pen.g().translate(0, 0.16);
        pen.fill(BlastShapes.heap(out * 0.88, out * 0.24, FLAT, 6, 0, a.seed()), EffectLook.AMBER_SHADE, 0.7);
        pen.g().translate(0, -0.015);
        pen.fill(BlastShapes.heap(out * 0.76, out * 0.22, FLAT, 6, 0, a.seed()), EffectLook.AMBER_BODY, 0.6);
        pen.g().scale(1, FLAT);
        pen.fill(BlastShapes.streak(out * 0.84, Math.PI * 0.06, 0.8, out * 0.14), EffectLook.AMBER_GLOSS, 0.8);
    }

    private static void lump(BlastPen pen, AmberDraw a) {
        double size = (1 - Easing.inOut(a.gone())) * (1 - Easing.inOut(0.3, 1, a.taken()));
        double high = 0;
        double wide = 1;
        double tall = 1;
        double broad = HALF * size * (SHRUNK + (1 - SHRUNK) * a.left());
        double stands = TALL * size * (MELTED + (1 - MELTED) * a.left());
        if (a.shed()) {
            double gathered = Easing.out(a.came());
            wide = 1.5 - 0.5 * gathered;
            tall = 0.35 + 0.65 * gathered;
        } else if (a.came() < DOWN) {
            double fallen = a.came() / DOWN;
            high = FROM_HIGH * (1 - fallen * fallen);
            wide = 0.86;
            tall = 1.2;
        } else {
            double settled = (a.came() - DOWN) / (1 - DOWN);
            double squashed = Math.cos(settled * Math.PI * 1.5) * (1 - settled) * 0.3;
            wide = 1 + squashed;
            tall = 1 - squashed;
            splats(pen, a, settled);
        }
        // Pulled at, it slumps toward whoever takes it.
        wide *= 1 + 0.25 * Easing.inOut(0, 0.5, a.taken());
        tall *= 1 - 0.55 * Easing.inOut(0, 0.7, a.taken());
        threads(pen, a, stands);
        if (size <= 0.02) {
            return;
        }
        AffineTransform kept = pen.g().getTransform();
        pen.g().translate(0, LOW - high);
        pen.g().scale(broad * wide, stands * tall);
        Shape whole = FlatShapes.smooth(LUMP);
        pen.g().scale(1.13, 1.1);
        pen.fill(whole, EffectLook.AMBER_DARK, 1);
        pen.g().scale(1 / 1.13, 1 / 1.1);
        pen.fill(whole, EffectLook.AMBER_SHADE, 1);
        pen.fill(FlatShapes.smooth(THROUGH), EffectLook.AMBER_LIT, 1);
        pen.fill(FlatShapes.smooth(LIT), EffectLook.AMBER_BODY, 1);
        gnat(pen);
        pen.fill(FlatShapes.smooth(GLOSS), EffectLook.AMBER_GLOSS, 1);
        pen.g().setTransform(kept);
    }

    /** What is shut in it, well off its middle: a gnat, its wings spread and its legs under it. */
    private static void gnat(BlastPen pen) {
        AffineTransform lump = pen.g().getTransform();
        pen.g().translate(0.04, -0.3);
        pen.g().rotate(0.5);
        pen.g().scale(1.25, 0.72);
        pen.fill(wing(-1), EffectLook.AMBER_LIT, 1);
        pen.fill(wing(0.62), EffectLook.AMBER_LIT, 1);
        for (int leg = 0; leg < 3; leg++) {
            double x = -0.02 + 0.12 * leg;
            pen.fill(FlatShapes.sliver(x, 0.04, x + 0.14 * (leg - 0.8), 0.42, 0.07), EffectLook.AMBER_DARK, 1);
        }
        pen.fill(new Ellipse2D.Double(-0.5, -0.09, 0.5, 0.18), EffectLook.AMBER_DARK, 1);
        pen.fill(new Ellipse2D.Double(-0.06, -0.12, 0.24, 0.22), EffectLook.AMBER_DARK, 1);
        pen.fill(new Ellipse2D.Double(0.16, -0.06, 0.16, 0.17), EffectLook.AMBER_DARK, 1);
        pen.g().setTransform(lump);
    }

    private static Shape wing(double side) {
        return FlatShapes.smooth(new double[][] {{0.06, 0}, {-0.1, side * 0.44}, {-0.42, side * 0.66}, {-0.52, side * 0.42}, {-0.22, side * 0.1}});
    }

    private static void splats(BlastPen pen, AmberDraw a, double settled) {
        if (settled >= 1) {
            return;
        }
        for (int i = 0; i < SPLATS; i++) {
            double angle = 2 * Math.PI * (i + 0.6 * Noise.of(a.seed(), i)) / SPLATS;
            double far = 0.65 + 0.35 * Noise.of(a.seed(), 10 + i);
            double k = 0.3 + 0.7 * settled;
            double[] at = BlastShapes.thrown(angle, far, 0.28, k, 0.75);
            double[] tail = BlastShapes.thrown(angle, far, 0.28, k - 0.2, 0.75);
            pen.fill(BlastShapes.drop(at[0], at[1], tail[0], tail[1], 0.08 * (1 - settled * settled)), EffectLook.AMBER_BODY, 1);
        }
    }

    /** Threads of warm air off it as its end is near. */
    private static void threads(BlastPen pen, AmberDraw a, double stands) {
        double strong = (0.6 * (1 - Easing.inOut(WARM, WARMS_FROM, a.left())) + 0.4 * a.gone()) * (1 - Easing.inOut(0, 0.3, a.taken()));
        for (int i = 0; i < THREADS; i++) {
            double rise = a.seconds() * 0.7 + i / (double) THREADS;
            double p = rise - Math.floor(rise);
            double x = (i - 1) * 0.17 + 0.05 * Math.sin(a.seconds() * 2 + i * 2);
            double from = LOW - stands * (1 - a.gone()) - 0.04 - p * 0.5;
            double seen = strong * Math.sin(Math.PI * p) * (1 - Easing.inOut(0.75, 1, a.gone()));
            if (a.came() >= 1 && seen > 0) {
                pen.fill(thread(x, from, 0.26 + 0.12 * (1 - a.left()) + 0.15 * a.gone(), 0.04, a.seconds() * 3 + i * 2), EffectLook.AMBER_GLOSS, seen);
            }
        }
    }

    /** A thread of warm air winding up from {@code x, y}. */
    private static Path2D.Double thread(double x, double y, double tall, double wide, double winds) {
        double sway = 0.07 * Math.sin(winds);
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x, y);
        p.curveTo(x - wide - sway, y - tall * 0.35, x + wide - sway, y - tall * 0.6, x + sway, y - tall);
        p.curveTo(x + wide * 2.4 - sway, y - tall * 0.6, x + wide - sway, y - tall * 0.3, x, y);
        p.closePath();
        return p;
    }

    /** The amber as it runs up over the body that took it, and back down to its feet. */
    static void paintTake(Graphics2D g2, AmberTakeDraw take) {
        Shape body = EnemySprites.silhouette(take.body());
        Rectangle2D box = body.getBounds2D();
        double p = take.p();
        double up = Math.min(Easing.inOut(0.12, 0.55, p), 1 - 0.86 * Easing.inOut(0.58, 1, p));
        if (up <= 0) {
            return;
        }
        double level = box.getMaxY() - box.getHeight() * 1.08 * up;
        BlastPen.round(g2, 0, 0, 1, pen -> {
            Area coat = new Area(runs(box, level, 0));
            coat.intersect(new Area(body));
            pen.fill(coat, EffectLook.AMBER_BODY, 0.9);
            Area deep = new Area(runs(box, level + box.getHeight() * 0.3, 1.7));
            deep.intersect(coat);
            pen.fill(deep, EffectLook.AMBER_SHADE, 0.75);
            Area light = new Area(coat);
            light.subtract(new Area(AffineTransform.getTranslateInstance(box.getWidth() * 0.09, box.getHeight() * 0.09).createTransformedShape(coat)));
            pen.fill(light, EffectLook.AMBER_GLOSS, 0.85);
        });
    }

    /** All of {@code box} under {@code level}, its upper edge in three lobes. */
    private static Shape runs(Rectangle2D box, double level, double turned) {
        double left = box.getMinX() - 1;
        double wide = box.getWidth() + 2;
        double lobe = box.getHeight() * 0.13;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(left, box.getMaxY() + 2);
        p.lineTo(left, level + lobe);
        for (int i = 0; i < 3; i++) {
            double high = lobe * (1.4 + 0.9 * Math.sin(turned + i * 2.1));
            double x = left + wide * i / 3;
            p.curveTo(x + wide * 0.07, level - high, x + wide * 0.26, level - high, x + wide / 3, level + lobe * 0.6);
        }
        p.lineTo(left + wide, box.getMaxY() + 2);
        p.closePath();
        return p;
    }
}
