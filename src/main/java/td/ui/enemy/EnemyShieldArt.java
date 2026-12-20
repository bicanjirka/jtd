package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.MarkerLooks;
import td.ui.paint.RoleColors;
import td.ui.paint.Stamps;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyShieldBreakDraw;
import td.ui.render.MarkerLook;
import td.ui.render.Palette;
import td.ui.render.ShieldLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.EnumMap;
import java.util.Map;

/**
 * Paints a shield as an egg of thin shell round its body: it closes from the feet up as it lands, holds clear in the
 * middle so the body keeps its colours, flares along its rim under a large hit, and cracks apart into pieces of itself.
 * A symbol, so it faces the viewer in one fixed light from the top left. The standing egg is a kept picture.
 */
final class EnemyShieldArt {

    private static final Color SHADOW = new Color(0x3a3220);
    private static final Color FLARE = new Color(0xFF, 0xF8, 0xDC);

    private static final double GLASS_ALPHA = 0.1;
    private static final double SHADE_ALPHA = 0.34;
    private static final double RIM_ALPHA = 0.95;
    private static final double GLOSS_ALPHA = 0.9;
    /** The rim, as a share of the smaller half-axis, and at least this many device pixels so it reads at 1x. */
    private static final float RIM_SHARE = 0.08f;
    private static final float RIM_LEAST = 1.5f;
    /** How far toward the light the clear middle lies, and how much smaller than the egg it is: what is left is its shade. */
    private static final double CLEAR_OFF = 0.1;
    private static final double CLEAR_SHARE = 0.9;
    /** How long the light takes to run once round the rim, in seconds, and how much of the rim it covers. */
    private static final double LIGHT_LAP = 3.6;
    private static final double LIGHT_SPAN = 0.17;
    /** How deep the open shell's mouth is seen, against its width. */
    private static final double LIP_TILT = 0.3;
    /** Where the two halves of the lip start, in degrees as {@link Arc2D} counts them. */
    private static final int NEAR_SIDE = 180;
    private static final int FAR_SIDE = 0;
    private static final int MOUTH_STEPS = 40;
    private static final int CURVE_STEPS = 10;
    private static final float STEPS_PER_PIXEL = 2f;

    /** Where the shell cracks, in shares of the way round it from its top, and how deep each piece reaches to its middle. */
    private static final double[] CRACKS = {0.04, 0.17, 0.3, 0.41, 0.55, 0.69, 0.8, 0.91};
    private static final double[] DEPTHS = {0.5, 0.68, 0.42, 0.62, 0.48, 0.7, 0.45, 0.6};
    private static final double THROWN = 0.62;
    private static final double TURNED = 1.3;
    private static final double SAGS = 0.35;
    private static final double PIECE_ALPHA = 0.72;

    private EnemyShieldArt() {
    }

    /** The tones of one shield's shell, all of its one colour. */
    private record Shell(Color glass, Color shade, Color rim, Color lit) {

        private static final Map<ShieldLook, Shell> OF = new EnumMap<>(Map.of(
                ShieldLook.ANY, of(MarkerLooks.color(MarkerLook.SHIELD)),
                ShieldLook.PHYSICAL, of(RoleColors.colorFor(Palette.DAMAGE_PHYSICAL)),
                ShieldLook.MAGIC, of(RoleColors.colorFor(Palette.DAMAGE_MAGIC))));

        private static Shell of(Color color) {
            return new Shell(color, BeingPainter.mix(color, SHADOW, 0.45), BeingPainter.mix(color, Color.WHITE, 0.35),
                    BeingPainter.mix(color, Color.WHITE, 0.82));
        }

        static Shell of(ShieldLook look) {
            return OF.get(look);
        }
    }

    private record Egg(ShieldLook look, int widthSteps, int heightSteps) {
    }

    private record Flare(int widthSteps, int heightSteps) {
    }

    static void paint(Graphics2D g2, EnemyEggDraw egg) {
        if (egg.alpha() <= 0f) {
            return;
        }
        int wide = Math.max(1, Math.round(egg.radiusX() * STEPS_PER_PIXEL));
        int high = Math.max(1, Math.round(egg.radiusY() * STEPS_PER_PIXEL));
        double rx = wide / STEPS_PER_PIXEL;
        double ry = high / STEPS_PER_PIXEL;
        Shell shell = Shell.of(egg.look());
        double reach = Math.max(rx, ry) + 2;
        float alpha = Math.min(1f, egg.alpha());
        Composite composite = g2.getComposite();
        Shape clip = g2.getClip();
        double closed = Easing.out(egg.closed());
        double front = ry - 2 * ry * closed;
        if (closed < 1) {
            g2.clip(Mouth.of(rx, ry, front, closed).below(egg.x(), egg.y(), reach));
        }
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, new Egg(egg.look(), wide, high), egg.x(), egg.y(), reach, g -> standing(g, shell, rx, ry));
        if (egg.flash() > 0f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, egg.flash() * alpha)));
            Stamps.paint(g2, new Flare(wide, high), egg.x(), egg.y(), reach + 2, g -> flare(g, rx, ry));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        g2.setClip(clip);
        g2.translate(egg.x(), egg.y());
        if (closed < 1) {
            lip(g2, Mouth.of(rx, ry, front, closed), NEAR_SIDE, FLARE, rimOf(g2, rx, ry));
        } else {
            double at = EnemyEffects.frac(egg.seconds() / LIGHT_LAP + egg.seed());
            g2.setColor(shell.lit());
            g2.fill(crescent(rx, ry, 1, at, at + LIGHT_SPAN, rimOf(g2, rx, ry) * 1.5));
        }
        g2.translate(-egg.x(), -egg.y());
        g2.setComposite(composite);
    }

    /** The far side of a shell that is still open, seen through its mouth: its wall and the far half of its lip. */
    static void paintMouth(Graphics2D g2, EnemyEggDraw egg) {
        if (egg.alpha() <= 0f) {
            return;
        }
        double rx = egg.radiusX();
        double ry = egg.radiusY();
        double closed = Easing.out(egg.closed());
        Mouth mouth = Mouth.of(rx, ry, ry - 2 * ry * closed, closed);
        Shell shell = Shell.of(egg.look());
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, egg.alpha())));
        g2.translate(egg.x(), egg.y());
        g2.setColor(EnemyEffects.faded(shell.shade(), SHADE_ALPHA));
        g2.fill(mouth.whole());
        lip(g2, mouth, FAR_SIDE, shell.rim(), rimOf(g2, rx, ry));
        g2.translate(-egg.x(), -egg.y());
        g2.setComposite(composite);
    }

    /** The open top of a shell that still closes, {@code half} wide to a side at the height {@code y} and {@code deep} to the eye. */
    private record Mouth(double half, double deep, double y) {

        static Mouth of(double rx, double ry, double y, double closed) {
            double half = halfWidthAt(rx, ry, y);
            return new Mouth(half, half * LIP_TILT * (1 - closed), y);
        }

        Ellipse2D.Double whole() {
            return new Ellipse2D.Double(-this.half, this.y - this.deep, this.half * 2, this.deep * 2);
        }

        /** One side of its lip, from {@code from} degrees round. */
        Arc2D.Double side(int from) {
            return new Arc2D.Double(-this.half, this.y - this.deep, this.half * 2, this.deep * 2, from, 180, Arc2D.OPEN);
        }

        /** All of an egg round {@code x, middle} that lies under the near side of its lip, out to {@code reach}. */
        Path2D.Double below(double x, double middle, double reach) {
            Path2D.Double below = new Path2D.Double();
            below.moveTo(-reach, this.y);
            below.append(this.side(NEAR_SIDE), true);
            below.lineTo(reach, this.y);
            below.lineTo(reach, reach);
            below.lineTo(-reach, reach);
            below.closePath();
            below.transform(AffineTransform.getTranslateInstance(x, middle));
            return below;
        }
    }

    private static void lip(Graphics2D g2, Mouth mouth, int side, Color color, double rim) {
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (rim * 1.3), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(color);
        g2.draw(mouth.side(side));
        g2.setStroke(stroke);
    }

    /** Half the egg's width at the height {@code y}. */
    private static double halfWidthAt(double rx, double ry, double y) {
        double best = 0;
        double gap = Double.MAX_VALUE;
        for (int i = 0; i <= MOUTH_STEPS; i++) {
            double[] p = at(rx, ry, 0.5 * i / MOUTH_STEPS);
            if (Math.abs(p[1] - y) < gap) {
                gap = Math.abs(p[1] - y);
                best = p[0];
            }
        }
        return best;
    }

    private static void standing(Graphics2D g, Shell shell, double rx, double ry) {
        Path2D.Double egg = outline(rx, ry);
        Area shade = new Area(egg);
        AffineTransform toLight = AffineTransform.getTranslateInstance(-rx * CLEAR_OFF, -ry * CLEAR_OFF);
        toLight.scale(CLEAR_SHARE, CLEAR_SHARE);
        shade.subtract(new Area(toLight.createTransformedShape(egg)));
        g.setColor(EnemyEffects.faded(shell.glass(), GLASS_ALPHA));
        g.fill(egg);
        g.setColor(EnemyEffects.faded(shell.shade(), SHADE_ALPHA));
        g.fill(shade);
        g.setStroke(new BasicStroke((float) rimOf(g, rx, ry), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(EnemyEffects.faded(shell.rim(), RIM_ALPHA));
        g.draw(egg);
        g.setColor(EnemyEffects.faded(shell.lit(), GLOSS_ALPHA));
        double wide = Math.max(1.1 / zoom(g), Math.min(rx, ry) * 0.17);
        g.fill(crescent(rx, ry, 0.78, 0.74, 0.91, wide));
        g.fill(crescent(rx, ry, 0.78, 0.94, 0.975, wide * 0.8));
    }

    /** The rim as a large hit lights it, whole and broad. */
    private static void flare(Graphics2D g, double rx, double ry) {
        Path2D.Double shell = outline(rx, ry);
        g.setStroke(new BasicStroke((float) (rimOf(g, rx, ry) * 2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(FLARE);
        g.draw(shell);
    }

    /** The shell cracked along its seams, each piece thrown out the way it faced, turning as it sags and shrinks away. */
    static void paintBreak(Graphics2D g2, EnemyShieldBreakDraw broken) {
        Shell shell = Shell.of(broken.look());
        double p = Math.clamp(broken.progress(), 0, 1);
        double rx = broken.radiusX();
        double ry = broken.radiusY();
        AffineTransform save = g2.getTransform();
        g2.translate(broken.x(), broken.y());
        double size = 1 - Easing.inOut(0.25, 1, p);
        double out = Easing.out(p);
        for (int i = 0; i < CRACKS.length && size > 0.02; i++) {
            double from = CRACKS[i];
            double to = i + 1 < CRACKS.length ? CRACKS[i + 1] : 1 + CRACKS[0];
            double[] middle = at(rx, ry, (from + to) / 2);
            double cx = middle[0] * 0.8;
            double cy = middle[1] * 0.8;
            double far = THROWN * (0.75 + 0.5 * EnemyEffects.frac(broken.seed() + i * 0.618));
            AffineTransform at = new AffineTransform();
            at.translate(cx + middle[0] * far * out, cy + middle[1] * far * out + ry * SAGS * p * p);
            at.rotate((i % 2 == 0 ? 1 : -1) * TURNED * out * (0.6 + 0.2 * (i % 3)));
            at.scale(size, size);
            at.translate(-cx, -cy);
            boolean lit = middle[0] + middle[1] < 0;
            double glare = Math.max(0, 1 - p * 5);
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(lit ? shell.rim() : shell.shade(), FLARE, glare), PIECE_ALPHA * broken.alpha()));
            g2.fill(at.createTransformedShape(piece(rx, ry, from, to, DEPTHS[i])));
            g2.setColor(EnemyEffects.faded(lit ? shell.lit() : shell.rim(), broken.alpha()));
            g2.fill(at.createTransformedShape(edge(rx, ry, from, to, 0.86)));
        }
        g2.setTransform(save);
    }

    /** One piece of shell from {@code from} to {@code to} round the egg, broken to a point {@code depth} of the way in. */
    private static Path2D.Double piece(double rx, double ry, double from, double to, double depth) {
        Path2D.Double piece = new Path2D.Double();
        for (int i = 0; i <= CURVE_STEPS; i++) {
            double[] p = at(rx, ry, from + (to - from) * i / CURVE_STEPS);
            FlatShapes.to(piece, p[0], p[1]);
        }
        double[] near = at(rx, ry, from + (to - from) * 0.7);
        double[] tip = at(rx, ry, from + (to - from) * 0.35);
        FlatShapes.to(piece, near[0] * (1 - depth * 0.55), near[1] * (1 - depth * 0.55));
        FlatShapes.to(piece, tip[0] * (1 - depth), tip[1] * (1 - depth));
        piece.closePath();
        return piece;
    }

    private static Path2D.Double edge(double rx, double ry, double from, double to, double inner) {
        Path2D.Double edge = new Path2D.Double();
        for (int i = 0; i <= CURVE_STEPS * 2 + 1; i++) {
            boolean out = i <= CURVE_STEPS;
            double t = (double) (out ? i : CURVE_STEPS * 2 + 1 - i) / CURVE_STEPS;
            double[] p = at(rx, ry, from + (to - from) * t);
            FlatShapes.to(edge, p[0] * (out ? 1 : inner), p[1] * (out ? 1 : inner));
        }
        edge.closePath();
        return edge;
    }

    /** A light along the shell at {@code share} of its size, {@code wide} in its middle and sharp at both ends. */
    private static Path2D.Double crescent(double rx, double ry, double share, double from, double to, double wide) {
        Path2D.Double light = new Path2D.Double();
        for (int i = 0; i <= CURVE_STEPS * 2; i++) {
            boolean out = i <= CURVE_STEPS;
            double t = (double) (out ? i : CURVE_STEPS * 2 - i) / CURVE_STEPS;
            double[] p = at(rx, ry, from + (to - from) * t);
            double off = wide / 2 * Math.sin(Math.PI * t) / Math.min(rx, ry) * (out ? 1 : -1);
            FlatShapes.to(light, p[0] * (share + off), p[1] * (share + off));
        }
        light.closePath();
        return light;
    }

    private static Path2D.Double outline(double rx, double ry) {
        Path2D.Double egg = new Path2D.Double();
        egg.moveTo(0, -ry);
        egg.curveTo(rx * 0.72, -ry, rx, -ry * 0.18, rx, ry * 0.2);
        egg.curveTo(rx, ry * 0.72, rx * 0.58, ry * 0.92, 0, ry * 0.92);
        egg.curveTo(-rx * 0.58, ry * 0.92, -rx, ry * 0.72, -rx, ry * 0.2);
        egg.curveTo(-rx, -ry * 0.18, -rx * 0.72, -ry, 0, -ry);
        egg.closePath();
        return egg;
    }

    /** The point {@code round} of the way round the outline, clockwise from its top. */
    private static double[] at(double rx, double ry, double round) {
        double turn = EnemyEffects.frac(round);
        boolean left = turn > 0.5;
        double half = left ? 1 - turn : turn;
        double[] p = half <= 0.25
                ? bezier(half * 4, 0, -1, 0.72, -1, 1, -0.18, 1, 0.2)
                : bezier(half * 4 - 1, 1, 0.2, 1, 0.72, 0.58, 0.92, 0, 0.92);
        return new double[] {(left ? -1 : 1) * p[0] * rx, p[1] * ry};
    }

    private static double[] bezier(double t, double... c) {
        double u = 1 - t;
        double a = u * u * u;
        double b = 3 * u * u * t;
        double d = 3 * u * t * t;
        double e = t * t * t;
        return new double[] {a * c[0] + b * c[2] + d * c[4] + e * c[6], a * c[1] + b * c[3] + d * c[5] + e * c[7]};
    }

    private static double rimOf(Graphics2D g, double rx, double ry) {
        return Math.max(RIM_LEAST / zoom(g), RIM_SHARE * Math.min(rx, ry));
    }

    private static double zoom(Graphics2D g) {
        return Math.max(1e-3, g.getTransform().getScaleX());
    }
}
