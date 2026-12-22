package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.FieldRule;
import td.ui.paint.FlatShapes;
import td.ui.paint.ZoneLooks;
import td.ui.render.EffectLook;
import td.ui.render.FlatPiece;
import td.ui.render.ZoneLook;
import td.ui.render.ZoneStandingDraw;

import java.awt.Color;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * The grounds enemies leave: each one's field in the colour of what it gives, and the one thing that stands on it: leaves
 * where it heals, columns where it hardens too, rain, whirlwinds, a mine with a shell in it, a parcel, shards of
 * mirror that dazzle towers, stings that jam them. A piece lies still for nobody and moves while its ground is at work;
 * only rain always falls. In cells.
 */
final class LeftGroundArt {

    static final FieldRule HEALING = field(ZoneLook.HEALING, 0x2e6a40, 120, 150);
    static final FieldRule HARDENING = field(ZoneLook.HARDENING, 0x4e5e58, 130, 150);
    static final FieldRule RAIN = field(ZoneLook.RAIN, 0x2c5486, 130, 150);
    static final FieldRule HASTE = field(ZoneLook.HASTE, 0x23686c, 100, 140);
    static final FieldRule WARD = field(ZoneLook.WARD, 0x626128, 110, 170);
    static final FieldRule PARCEL = field(ZoneLook.PARCEL, 0x66502e, 120, 170);
    /** The fields that work on towers lie wide and long under them, so they are quiet. */
    static final FieldRule BLINDING = field(ZoneLook.BLINDING, 0x7a4672, 58, 130);
    static final FieldRule JAMMING = field(ZoneLook.JAMMING, 0x4e4674, 70, 140);

    /** The share of a drop's time it falls for, and the share of its ring's its droplet hops for. */
    private static final double FALLS = 0.52;
    /** How high a drop falls from, in sizes. */
    private static final double DROPS_FROM = 3.4;
    private static final double HOP = 0.45;
    /** How many bands a whirlwind has. */
    private static final int BANDS = 4;
    /** A broken pane's corners in sizes, its foot first, one upper corner whole and the other broken away. */
    private static final double[][] PANE = {{0.44, 0.05}, {-0.42, 0.03}, {-0.46, -0.9}, {-0.04, -0.97}, {0.07, -0.62}, {0.2, -0.68}, {0.47, -0.3}};

    private LeftGroundArt() {
    }

    private static FieldRule field(ZoneLook look, int fill, int alpha, int rimAlpha) {
        return FieldRule.of(new Color(fill), alpha).withRim(ZoneLooks.color(look), rimAlpha);
    }

    static void paint(BlastPen pen, FlatPiece piece, ZoneStandingDraw standing) {
        double size = standing.sizeCells();
        double up = standing.fade();
        double phase = standing.phase();
        double stir = standing.stir();
        int side = standing.variant() % 2 == 0 ? 1 : -1;
        switch (piece) {
            case LEAVES -> leaves(pen, size * up, side * 0.12 + stir * 0.22 * Math.sin(Math.TAU * phase), side);
            case COLUMNS -> columns(pen, size, up, side, stir * (0.5 + 0.5 * Math.sin(Math.TAU * phase)));
            case RAIN -> rain(pen, size * up, phase, side);
            case WIND -> wind(pen, size * up, phase, stir);
            case MINE -> mine(pen, size, up);
            case PARCEL -> parcel(pen, size, up);
            case MIRROR -> mirror(pen, size * up, standing.variant(), phase, stir);
            case STING -> sting(pen, size * up, side, phase, stir);
            case FLAME, BUBBLE, CRYSTAL, FLARE -> throw new IllegalArgumentException("No enemy leaves " + piece);
        }
    }

    /** Two broad leaves and a small one on a short stem, leaning by {@code lean}. */
    private static void leaves(BlastPen pen, double high, double lean, int side) {
        if (high <= 0.02) {
            return;
        }
        double fork = -high * 0.28;
        pen.fill(FlatShapes.polygon(new double[] {-high * 0.07, 0}, new double[] {-high * 0.04 + lean * high * 0.3, fork - high * 0.1},
                new double[] {high * 0.04 + lean * high * 0.3, fork - high * 0.1}, new double[] {high * 0.07, 0}), EffectLook.LEAF_SHADE, 1);
        leaf(pen, lean * high * 0.3, fork, -Math.PI / 2 - side * 0.95 + lean, high * 0.78, side > 0);
        leaf(pen, lean * high * 0.3, fork, -Math.PI / 2 + side * 0.8 + lean, high * 0.66, side < 0);
        leaf(pen, lean * high * 0.3, fork - high * 0.04, -Math.PI / 2 + lean * 1.6, high * 0.62, true);
    }

    /** One leaf from {@code x, y} along {@code way}, its one half lit and the other plain. */
    private static void leaf(BlastPen pen, double x, double y, double way, double length, boolean lit) {
        double cos = Math.cos(way);
        double sin = Math.sin(way);
        double half = length * 0.3;
        double[] foot = {x, y};
        double[] tip = {x + cos * length, y + sin * length};
        Path2D.Double left = new Path2D.Double();
        left.moveTo(foot[0], foot[1]);
        left.quadTo(x + cos * length * 0.45 + sin * half * 1.9, y + sin * length * 0.45 - cos * half * 1.9, tip[0], tip[1]);
        left.closePath();
        Path2D.Double right = new Path2D.Double();
        right.moveTo(foot[0], foot[1]);
        right.quadTo(x + cos * length * 0.45 - sin * half * 1.9, y + sin * length * 0.45 + cos * half * 1.9, tip[0], tip[1]);
        right.closePath();
        pen.fill(left, lit ? EffectLook.LEAF_LIT : EffectLook.LEAF, 1);
        pen.fill(right, lit ? EffectLook.LEAF : EffectLook.LEAF_SHADE, 1);
    }

    /** Three cut columns of stone grown together, the middle one highest, their tops brighter as {@code lit}. */
    private static void columns(BlastPen pen, double size, double up, int side, double lit) {
        column(pen, side * size * 0.3, -size * 0.1, size * 0.23, size * 0.62 * up, lit);
        column(pen, 0, 0, size * 0.27, size * 0.95 * up, lit);
        column(pen, -side * size * 0.36, size * 0.1, size * 0.22, size * 0.42 * up, lit);
    }

    private static void column(BlastPen pen, double x, double y, double half, double high, double lit) {
        if (high <= 0.02) {
            return;
        }
        double flat = half * 0.55;
        double top = y - high;
        pen.fill(FlatShapes.polygon(new double[] {x - half, top}, new double[] {x - half * 0.1, top + flat}, new double[] {x - half * 0.1, y + flat},
                new double[] {x - half, y}), EffectLook.COLUMN, 1);
        pen.fill(FlatShapes.polygon(new double[] {x - half * 0.1, top + flat}, new double[] {x + half, top}, new double[] {x + half, y},
                new double[] {x - half * 0.1, y + flat}), EffectLook.COLUMN_SHADE, 1);
        Path2D.Double cut = FlatShapes.polygon(new double[] {x - half, top}, new double[] {x - half * 0.1, top + flat}, new double[] {x + half, top},
                new double[] {x + half * 0.1, top - flat});
        pen.fill(cut, EffectLook.COLUMN_TOP, 1);
        pen.fill(cut, Color.WHITE, 0.45 * lit);
    }

    /** Two drops by turns, so that one is always in the air: {@code phase} runs through both. */
    private static void rain(BlastPen pen, double size, double phase, int side) {
        drop(pen, -side * size * 0.75, size * 0.25, size, phase);
        drop(pen, side * size * 0.75, -size * 0.25, size * 0.85, (phase + 0.5) % 1);
    }

    /** A drop that falls on {@code x, y}, the ring it makes and one droplet hopping out of that. */
    private static void drop(BlastPen pen, double x, double y, double size, double phase) {
        if (phase < FALLS) {
            double k = phase / FALLS;
            double head = y - size * DROPS_FROM * (1 - k);
            double wide = size * 0.15 * Math.min(1, k * 5);
            pen.fill(FlatShapes.polygon(new double[] {x - wide, head}, new double[] {x, head - size * 1.1 * Math.min(1, k * 2.5)}, new double[] {x + wide, head}),
                    EffectLook.RAIN_LIT, 1);
            pen.fill(BlastPen.circle(x, head, wide), EffectLook.RAIN_LIT, 1);
        } else {
            double k = (phase - FALLS) / (1 - FALLS);
            ring(pen, x, y, size * (0.2 + 0.7 * Easing.out(k)), size * 0.22 * (1 - k));
            if (k < HOP) {
                double hop = Math.sin(Math.PI * k / HOP) * size * 0.7;
                pen.fill(BlastPen.circle(x + size * 0.4 * k / HOP, y - hop, size * 0.13 * (1 - k / HOP / 2)), EffectLook.RAIN_LIT, 1);
            }
        }
    }

    /** A ring on water, seen from the side a little. */
    private static void ring(BlastPen pen, double x, double y, double out, double wide) {
        if (wide > 0.003 && out > wide) {
            double flat = 0.6;
            pen.fill(BlastShapes.ring(new Path2D.Double(ellipseAt(x, y, out, out * flat)), ellipseAt(x, y, out - wide, (out - wide) * flat)),
                    EffectLook.RAIN_DROP, 1);
        }
    }

    /**
     * A small whirlwind standing on its foot: bands of wind one over another, wider the higher, its back seen darker through
     * the gaps. Stirred, the bands swing round and the whole leans about.
     */
    private static void wind(BlastPen pen, double size, double phase, double stir) {
        if (size <= 0.02) {
            return;
        }
        pen.fill(ellipseAt(0, 0, size * 0.2, size * 0.08), EffectLook.HASTE_WIND_SHADE, 0.7);
        for (int i = 0; i < BANDS; i++) {
            double up = (double) i / (BANDS - 1);
            double half = size * (0.13 + 0.37 * up);
            double y = -size * (0.08 + 0.8 * up);
            double swing = Math.sin(Math.TAU * (phase + i * 0.19)) * stir;
            double x = size * (0.1 * Math.sin(i * 1.9) + 0.09 * swing * (0.4 + up));
            double thick = size * (0.1 + 0.08 * up);
            pen.fill(band(x, y, half, half * 0.3, thick * 0.6, -1), EffectLook.HASTE_WIND_SHADE, 1);
            pen.fill(band(x + half * 0.08 * swing, y, half, half * 0.34, thick, 1), EffectLook.HASTE_WIND, 1);
        }
    }

    /** One side of a flat loop, {@code near} 1 for the side towards us: a crescent broad in its middle and sharp at both ends. */
    private static Path2D.Double band(double x, double y, double half, double deep, double thick, int near) {
        Path2D.Double band = new Path2D.Double();
        band.moveTo(x - half, y - thick * 0.3 * near);
        band.curveTo(x - half * 0.7, y + near * (deep + thick * 0.7), x + half * 0.7, y + near * (deep + thick * 0.7), x + half, y - thick * 0.5 * near);
        band.curveTo(x + half * 0.6, y + near * (deep - thick * 0.45), x - half * 0.6, y + near * (deep - thick * 0.45), x - half, y - thick * 0.3 * near);
        band.closePath();
        return band;
    }

    /** A plate set in the ground and the shell that bulges out of it as it arms. */
    private static void mine(BlastPen pen, double size, double armed) {
        plate(pen, 0, size * 0.2, size, EffectLook.WARD_PLATE_SHADE);
        plate(pen, 0, size * 0.05, size, EffectLook.WARD_PLATE);
        double half = size * 0.62;
        double flat = half * 0.6;
        double foot = size * 0.03;
        pen.fill(ellipseAt(0, foot, half * 1.12, flat * 1.12), EffectLook.WARD_PLATE_SHADE, 1);
        double high = size * 0.72 * Easing.out(armed);
        if (high > 0.02) {
            pen.fill(dome(0, foot, half, flat, high), EffectLook.WARD_SHELL_SHADE, 1);
            pen.fill(dome(-half * 0.12, foot - flat * 0.08, half * 0.84, flat * 0.8, high * 0.93), EffectLook.WARD_SHELL, 1);
            pen.fill(FlatShapes.sliver(-half * 0.56, foot - high * 0.35, -half * 0.12, foot - high * 1.12, size * 0.13), EffectLook.WARD_SHELL_LIT, 1);
        }
    }

    /** A dome {@code high} over its round foot. */
    private static Path2D.Double dome(double x, double y, double half, double flat, double high) {
        Path2D.Double dome = new Path2D.Double();
        double top = y - Math.max(flat, high * 1.25);
        dome.moveTo(x - half, y);
        dome.curveTo(x - half, y + (top - y) * 0.75, x - half * 0.55, top, x, top);
        dome.curveTo(x + half * 0.55, top, x + half, y + (top - y) * 0.75, x + half, y);
        dome.curveTo(x + half, y + flat * 0.55, x + half * 0.55, y + flat, x, y + flat);
        dome.curveTo(x - half * 0.55, y + flat, x - half, y + flat * 0.55, x - half, y);
        dome.closePath();
        return dome;
    }

    private static Ellipse2D.Double ellipseAt(double x, double y, double rx, double ry) {
        return new Ellipse2D.Double(x - rx, y - ry, rx * 2, ry * 2);
    }

    private static void plate(BlastPen pen, double x, double y, double r, EffectLook look) {
        double[][] corners = new double[8][];
        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.5) * Math.PI / 4;
            corners[i] = new double[] {x + Math.cos(angle) * r, y + Math.sin(angle) * r * 0.62};
        }
        pen.fill(FlatShapes.polygon(corners), look, 1);
    }

    /** A tied box, its bow springing up as it arms. */
    private static void parcel(BlastPen pen, double size, double armed) {
        double w = size * 0.85;
        double d = size * 0.5;
        double h = size * 0.75;
        double y = size * 0.45;
        pen.fill(box(-w, y - h, w, y), EffectLook.PARCEL_BOX, 1);
        pen.fill(box(w * 0.45, y - h, w, y), EffectLook.PARCEL_SHADE, 1);
        pen.fill(FlatShapes.polygon(new double[] {-w, y - h}, new double[] {-w * 0.72, y - h - d}, new double[] {w * 0.72, y - h - d},
                new double[] {w, y - h}), EffectLook.PARCEL_LIT, 1);
        double r = size * 0.14;
        pen.fill(box(-r, y - h, r, y), EffectLook.PARCEL_RIBBON, 1);
        pen.fill(FlatShapes.polygon(new double[] {-r, y - h}, new double[] {-r * 0.8, y - h - d}, new double[] {r * 0.8, y - h - d},
                new double[] {r, y - h}), EffectLook.PARCEL_RIBBON, 1);
        double bow = Easing.out(armed) * size * 0.62;
        double top = y - h - d * 0.55;
        if (bow > 0.02) {
            loop(pen, top, bow, -1, EffectLook.PARCEL_RIBBON_LIT);
            loop(pen, top, bow, 1, EffectLook.PARCEL_RIBBON);
            pen.fill(ellipseAt(0, top, bow * 0.2, bow * 0.17), EffectLook.PARCEL_RIBBON_LIT, 1);
        }
    }

    /** One loop of a bow, round and falling outward. */
    private static void loop(BlastPen pen, double y, double bow, int side, EffectLook look) {
        Path2D.Double loop = new Path2D.Double();
        loop.moveTo(0, y);
        loop.curveTo(side * bow * 0.25, y - bow * 1.05, side * bow * 1.3, y - bow * 0.85, side * bow * 1.05, y - bow * 0.15);
        loop.curveTo(side * bow * 0.95, y + bow * 0.2, side * bow * 0.4, y + bow * 0.12, 0, y);
        loop.closePath();
        pen.fill(loop, look, 1);
    }

    private static Path2D.Double box(double x0, double y0, double x1, double y1) {
        return FlatShapes.polygon(new double[] {x0, y0}, new double[] {x1, y0}, new double[] {x1, y1}, new double[] {x0, y1});
    }

    /**
     * A broken pane of mirror standing out of the ground, one corner of it broken away and two bars of light slanting
     * across it; while it dazzles someone the bars run to and fro.
     */
    static void mirror(BlastPen pen, double size, int variant, double phase, double stir) {
        if (size <= 0.02) {
            return;
        }
        int side = variant % 2 == 0 ? 1 : -1;
        double lean = side * (0.1 + 0.06 * (variant % 3));
        pen.fill(pane(size, side, lean, -size * 0.09), EffectLook.MIRROR_SHADE, 1);
        Path2D.Double pane = pane(size, side, lean, 0);
        pen.fill(pane, EffectLook.MIRROR, 1);
        double at = size * (0.3 * stir * Math.sin(Math.TAU * phase) - 0.08);
        Area light = new Area(bar(at, size * 0.2, size));
        light.add(new Area(bar(at + size * 0.3, size * 0.08, size)));
        light.intersect(new Area(pane));
        pen.fill(light, EffectLook.MIRROR_LIT, 1);
    }

    /** A pane's outline {@code off} to its side: {@code side} turns it round and {@code lean} pushes its top over. */
    private static Path2D.Double pane(double size, int side, double lean, double off) {
        double[][] corners = new double[PANE.length][];
        for (int i = 0; i < PANE.length; i++) {
            double up = PANE[i][1];
            corners[i] = new double[] {(PANE[i][0] * side - up * lean) * size + off, up * size};
        }
        return FlatShapes.polygon(corners);
    }

    /** A bar of light {@code wide} across a pane, slanting. */
    private static Path2D.Double bar(double x, double wide, double size) {
        return FlatShapes.polygon(new double[] {x - size * 0.4, size * 0.2}, new double[] {x - size * 0.4 + wide, size * 0.2},
                new double[] {x + size * 0.4 + wide, -size * 1.1}, new double[] {x + size * 0.4, -size * 1.1});
    }

    /** A hooked sting broken off in the ground, banded at its root; while it jams someone, a crooked spark jumps off its point. */
    private static void sting(BlastPen pen, double size, int side, double phase, double stir) {
        if (size <= 0.02) {
            return;
        }
        pen.fill(hook(size, side, 0, 1), EffectLook.STING_SHADE, 1);
        pen.fill(hook(size, side, 0, 0.5), EffectLook.STING, 1);
        pen.fill(rootBand(size, side), EffectLook.STING_LIT, 1);
        double strength = stir * Math.sin(Math.PI * Math.min(1, phase * 2.2));
        if (strength > 0.05) {
            spark(pen, side * size * 0.6, -size * 0.92, side, size * 0.5, strength);
        }
    }

    /** A sting's outline from its back, {@code from} across it, to {@code to}: broad at the root, its point hooked to {@code side}. */
    static Path2D.Double hook(double size, int side, double from, double to) {
        Path2D.Double hook = new Path2D.Double();
        double back = -0.3 + 0.5 * from;
        double front = -0.3 + 0.5 * to;
        hook.moveTo(side * size * back, size * 0.04);
        hook.curveTo(side * size * (back - 0.02), -size * 0.55, side * size * 0.05, -size * 0.98, side * size * 0.58, -size * 0.95);
        hook.curveTo(side * size * (0.2 + 0.1 * to), -size * (0.95 - 0.2 * to), side * size * (front + 0.0), -size * 0.5, side * size * front, size * (0.04 + 0.04 * Math.sin(Math.PI * to)));
        hook.closePath();
        return hook;
    }

    /** The band across a sting's root. */
    static Path2D.Double rootBand(double size, int side) {
        return FlatShapes.polygon(new double[] {-side * size * 0.29, -size * 0.2}, new double[] {side * size * 0.2, -size * 0.14},
                new double[] {side * size * 0.185, -size * 0.27}, new double[] {-side * size * 0.27, -size * 0.34});
    }

    /** A crooked spark jumping from {@code x, y} out to {@code side}, thinner as it dies. */
    private static void spark(BlastPen pen, double x, double y, int side, double length, double strength) {
        double wide = length * 0.2 * strength;
        pen.fill(FlatShapes.polygon(new double[] {x, y - wide * 0.3}, new double[] {x + side * length * 0.5, y - length * 0.28},
                new double[] {x + side * length * 0.45, y - length * 0.02}, new double[] {x + side * length, y - length * 0.2},
                new double[] {x + side * length * 0.36, y - length * 0.02 + wide * 1.3}, new double[] {x + side * length * 0.38, y - length * 0.28 + wide * 1.3}),
                EffectLook.STING_LIT, 1);
    }
}
