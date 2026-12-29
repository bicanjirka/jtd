package td.ui.enemy;

import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.EnemyHoldDraw;
import td.ui.render.MarkerLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Paints a body that something wet clings to. In amber it wades: a thick puddle under it with what it trails behind, and
 * the amber up round its feet before it. Soaked with water it has a cap of it on its head running down its sides, and a
 * clear puddle under it, or, standing in water, that up round its feet and a ripple on it. Off both fall slow drops. All but the drops is kept as pictures.
 */
final class SoakArt {

    /** The puddle under a body, in its radii, and how flat it lies. */
    private static final double[][] PUDDLE = {{-1.3, 0.05}, {-1.05, -0.32}, {-0.5, -0.4}, {0, -0.52}, {0.6, -0.4}, {1.15, -0.34}, {1.32, 0.06}, {1.0, 0.36},
        {0.45, 0.4}, {-0.1, 0.55}, {-0.7, 0.42}, {-1.14, 0.38}};
    private static final double[][] PUDDLE_LIT = {{-1.1, 0.14}, {-0.8, 0.3}, {-0.1, 0.42}, {0.5, 0.3}, {0.95, 0.22}, {0.5, 0.18}, {-0.1, 0.24}, {-0.7, 0.16}};
    /** The amber up round its feet, the light on its upper edge, and the light through it. */
    private static final double[][] BOOTS = {{-0.92, 0.2}, {-0.86, -0.1}, {-0.55, -0.3}, {-0.18, -0.08}, {0.2, -0.36}, {0.56, -0.08}, {0.84, -0.18}, {0.94, 0.18},
        {0.55, 0.4}, {0, 0.46}, {-0.55, 0.4}};
    private static final double[][] BOOTS_LIT = {{-0.82, 0.08}, {-0.8, -0.08}, {-0.55, -0.24}, {-0.18, 0}, {0.2, -0.28}, {0.56, 0}, {0.8, -0.08}, {0.8, 0.02},
        {0.56, 0.12}, {0.2, -0.12}, {-0.18, 0.14}, {-0.55, -0.1}};
    /** The water on its head, in hulls round its middle: a cap, and two runs of it down its sides. */
    private static final double[][] CAP = {{-0.72, 0.08}, {-0.74, -0.4}, {-0.46, -0.78}, {0, -0.92}, {0.46, -0.78}, {0.72, -0.42}, {0.7, -0.18},
        {0.5, -0.4}, {0.26, -0.6}, {0.18, -0.24}, {0.06, -0.24}, {-0.02, -0.62}, {-0.34, -0.56}, {-0.52, -0.3}, {-0.58, 0.06}};
    private static final double[][] CAP_LIT = {{-0.62, -0.34}, {-0.48, -0.62}, {-0.12, -0.82}, {0.2, -0.82}, {-0.08, -0.7}, {-0.36, -0.52}, {-0.52, -0.26}};
    /** The water a body stands in: up round it before it, and the light along its edge. */
    private static final double[][] WAIST = {{-1.02, 0.2}, {-0.96, 0}, {-0.66, 0.06}, {-0.36, -0.08}, {0, 0.05}, {0.38, -0.06}, {0.68, 0.06}, {0.98, -0.02}, {1.02, 0.2},
        {0.72, 0.42}, {0, 0.5}, {-0.72, 0.42}};
    private static final double[][] WAIST_LIT = {{-1.0, 0.1}, {-0.95, 0}, {-0.66, 0.07}, {-0.36, -0.07}, {0, 0.06}, {0.38, -0.05}, {0.68, 0.07}, {0.97, -0.01}, {0.98, 0.08},
        {0.68, 0.14}, {0.38, 0.03}, {0, 0.13}, {-0.36, 0.01}, {-0.66, 0.14}};
    /** The ripple it makes there, in degrees of it from where to how far: open at its sides, where those of a row would stack into a coil. */
    private static final double RIPPLE_FROM = 214;
    private static final double RIPPLE_OVER = 104;
    private static final double RIPPLE_WIDE = 1.5;
    private static final double RIPPLE_TALL = 0.68;
    private static final float RIPPLE_THICK = 0.1f;
    /** On a body whose hull is less than this, in board pixels, no cap is told: it stands in a larger puddle under one clear drop. */
    private static final float LEAST_HULL = 6.5f;
    private static final double LEAST_PUDDLE = 6;
    private static final double LEAST_DROP = 1.4;
    /** How far out of its middle a body's head stands, as a share of the radius of what wraps it. */
    private static final float CAP_IN = 0.8f;
    private static final float STEPS_PER_PIXEL = 2f;
    private static final double REACH = 2.6;
    private static final int WAYS = 8;
    private static final double AMBER_DROPS_PER_SECOND = 0.7;
    private static final double WATER_DROPS_PER_SECOND = 1.3;

    private SoakArt() {
    }

    private enum Part {
        /** The water round a body that stands in it, behind and before it. */
        RIPPLE,
        WAIST,
        UNDER,
        /** Under a body too small to show a puddle no wider than itself. */
        UNDER_SMALL,
        OVER
    }

    /** What clings, before or behind a body walking the {@code way}th of the ways told apart, at a size in half pixels. */
    private record Picture(MarkerLook look, Part part, int way, int steps) {
    }

    static void paint(Graphics2D g2, EnemyHoldDraw hold) {
        int side = Math.cos(hold.body().headingRadians()) >= 0 ? 1 : -1;
        boolean amber = hold.look() == MarkerLook.AMBERED;
        boolean onHead = !amber && hold.over();
        boolean small = !amber && hold.hull() < LEAST_HULL;
        if (small && hold.over()) {
            bigDrop(g2, hold, side);
            return;
        }
        float size = onHead ? hold.hull() * CAP_IN : (float) Math.max(hold.body().scale(), small ? LEAST_PUDDLE : 0);
        int steps = Math.max(1, Math.round(size * STEPS_PER_PIXEL));
        double unit = steps / STEPS_PER_PIXEL;
        Composite composite = g2.getComposite();
        if (hold.alpha() < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, hold.alpha()));
        }
        if (!amber && hold.level() > 0f) {
            wades(g2, hold);
        }
        if (!amber && !hold.over() && hold.level() >= 1f) {
            // No puddle lies on water.
            g2.setComposite(composite);
            return;
        }
        // Only what it trails behind it lies along its way; the rest turns no further than to the other side.
        int way = amber && !hold.over() ? Math.floorMod((int) Math.round(hold.body().headingRadians() * WAYS / (2 * Math.PI)), WAYS)
                : side > 0 ? 0 : WAYS / 2;
        Stamps.paint(g2, new Picture(hold.look(), hold.over() ? Part.OVER : small ? Part.UNDER_SMALL : Part.UNDER, way, steps), hold.body().x(), onHead ? hold.middle() : hold.body().y(),
                unit * REACH + 1, g -> {
                    g.scale(unit * side, unit);
                    if (amber && !hold.over()) {
                        wade(g, side, 2 * Math.PI * way / WAYS);
                    } else if (amber) {
                        fill(g, FlatShapes.smooth(BOOTS), EffectLook.AMBER_BODY, 0.88);
                        fill(g, FlatShapes.smooth(BOOTS_LIT), EffectLook.AMBER_GLOSS, 0.95);
                    } else {
                        water(g, hold.over(), small);
                    }
                });
        if (hold.over()) {
            drops(g2, hold, amber, side);
        }
        g2.setComposite(composite);
    }

    /** The water a body stands in, as strong as it stands deep: its ripple, or what is up round it before it. */
    private static void wades(Graphics2D g2, EnemyHoldDraw hold) {
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, hold.alpha() * hold.level()));
        int steps = Math.max(1, Math.round(Math.max(hold.body().scale(), (float) LEAST_PUDDLE) * STEPS_PER_PIXEL));
        double unit = steps / STEPS_PER_PIXEL;
        Stamps.paint(g2, new Picture(hold.look(), hold.over() ? Part.WAIST : Part.RIPPLE, 0, steps), hold.body().x(), hold.body().y(), unit * REACH + 1, g -> {
            g.scale(unit, unit);
            if (hold.over()) {
                fill(g, FlatShapes.smooth(WAIST), EffectLook.POND_DEEP, 0.85);
                fill(g, FlatShapes.smooth(WAIST_LIT), EffectLook.POND_LIT, 0.95);
            } else {
                g.setColor(EnemyEffects.faded(EffectLooks.color(EffectLook.POND_LIT), 0.55));
                g.setStroke(new BasicStroke(RIPPLE_THICK, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(-RIPPLE_WIDE, 0.18 - RIPPLE_TALL, RIPPLE_WIDE * 2, RIPPLE_TALL * 2, RIPPLE_FROM, RIPPLE_OVER, Arc2D.OPEN));
            }
        });
        g2.setComposite(composite);
    }

    /** The puddle under it and the two spots it left behind, walking to {@code heading}; mirrored where {@code side} is -1. */
    private static void wade(Graphics2D g, int side, double heading) {
        for (int i = 1; i <= 2; i++) {
            double back = 1.05 + 0.45 * i;
            double half = 0.32 - 0.07 * i;
            fill(g, new Ellipse2D.Double(-Math.cos(heading) * side * back - half, 0.12 - Math.sin(heading) * back * 0.85 - half / 2, half * 2, half),
                    EffectLook.AMBER_SHADE, 0.9);
        }
        g.scale(0.88, 0.88);
        puddle(g, EffectLook.AMBER_DARK, EffectLook.AMBER_SHADE, EffectLook.AMBER_LIT, 0.95);
    }

    private static void water(Graphics2D g, boolean over, boolean small) {
        if (over) {
            fill(g, FlatShapes.smooth(CAP), EffectLook.POND_WATER, 0.7);
            fill(g, FlatShapes.smooth(CAP_LIT), EffectLook.POND_CREST, 1);
            return;
        }
        g.scale(0.78, 0.78);
        // A small body hides what lies right under it.
        g.translate(0, small ? 0.3 : 0);
        puddle(g, EffectLook.POND_DEEP, small ? EffectLook.POND_WATER : EffectLook.POND_DEEP, EffectLook.POND_LIT, small ? 0.6 : 0.45);
    }

    /** One drop at a small body's side, large enough to be told at any zoom: it swells there, lets go and falls into the puddle. */
    private static void bigDrop(Graphics2D g2, EnemyHoldDraw hold, int side) {
        double beat = hold.seconds() * WATER_DROPS_PER_SECOND * 0.5 + hold.seed();
        double p = beat - Math.floor(beat);
        double fallen = p < 0.75 ? 0 : (p - 0.75) / 0.25;
        double half = LEAST_DROP * Math.min(1, 0.7 + p * 1.5) * (1 - 0.55 * fallen * fallen * fallen);
        double x = hold.body().x() - side * hold.hull() * 0.7;
        double from = hold.middle() - hold.hull() * 0.5;
        double y = from + (hold.body().y() + hold.hull() * 0.4 - from) * fallen * fallen;
        fill(g2, drop(x, y, half * 1.3), EffectLook.POND_DEEP, hold.alpha());
        fill(g2, drop(x, y, half), EffectLook.WET_DROP, hold.alpha());
        fill(g2, new Ellipse2D.Double(x - half * 0.6, y - half * 0.5, half * 0.7, half * 0.8), EffectLook.POND_CREST, hold.alpha());
    }

    private static void puddle(Graphics2D g, EffectLook edge, EffectLook body, EffectLook lit, double seen) {
        Path2D.Double whole = FlatShapes.smooth(PUDDLE);
        fill(g, whole, edge, seen);
        AffineTransform inner = AffineTransform.getTranslateInstance(0, -0.05);
        inner.scale(0.9, 0.82);
        fill(g, inner.createTransformedShape(whole), body, seen);
        fill(g, FlatShapes.smooth(PUDDLE_LIT), lit, seen);
    }

    /** Two drops off its sides, one after the other, each hanging, then falling to the ground beside its feet. */
    private static void drops(Graphics2D g2, EnemyHoldDraw hold, boolean amber, int side) {
        double r = hold.hull();
        double rate = amber ? AMBER_DROPS_PER_SECOND : WATER_DROPS_PER_SECOND;
        for (int i = 0; i < 2; i++) {
            double beat = hold.seconds() * rate + hold.seed() + i * 0.5;
            double p = beat - Math.floor(beat);
            double fallen = p < 0.35 ? 0 : (p - 0.35) / 0.65;
            double grown = Math.min(1, p / 0.35);
            double x = hold.body().x() + (i == 0 ? -0.86 : 0.74) * r * side;
            double from = hold.middle() + r * (i == 0 ? 0.05 : 0.2);
            double y = from + (hold.body().y() + r * 0.3 - from) * fallen * fallen;
            double half = r * (amber ? 0.19 : 0.17) * grown;
            fill(g2, drop(x, y, half), amber ? EffectLook.AMBER_BODY : EffectLook.POND_LIT, 1);
        }
    }

    private static Shape drop(double x, double y, double half) {
        Path2D.Double drop = new Path2D.Double();
        drop.moveTo(x, y - half * 2.3);
        drop.curveTo(x + half * 0.5, y - half * 1.1, x + half, y - half * 0.6, x + half, y);
        drop.curveTo(x + half, y + half * 1.3, x - half, y + half * 1.3, x - half, y);
        drop.curveTo(x - half, y - half * 0.6, x - half * 0.5, y - half * 1.1, x, y - half * 2.3);
        drop.closePath();
        return drop;
    }

    private static void fill(Graphics2D g, Shape shape, EffectLook look, double seen) {
        g.setColor(EnemyEffects.faded(EffectLooks.color(look), seen));
        g.fill(shape);
    }
}
