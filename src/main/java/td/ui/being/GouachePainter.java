package td.ui.being;

import td.ui.paint.SceneLight;
import td.ui.paint.Tones;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Paints the masses of a being in the {@link Being.Style#PAINTED} style, as gouache with the light from the top left: each
 * mass filled in its colour, two flat planes of shade toward the bottom right and two of light toward the top left, a few
 * brush dabs that follow its roundness, a lit and a shaded edge; a face on a head; a soft shadow under it. Nothing here is a
 * gradient but the shadow.
 */
final class GouachePainter {

    private static final int SOFT_DABS = 5;
    private static final int STONE_DABS = 7;
    private static final double GROUND_SHADOW_ALPHA = 0.6;
    private static final double HOVER_SHADOW_ALPHA = 0.32;
    /** The shadow falls a little right of and below the feet, squashed flat on the ground. */
    private static final double SHADOW_X = 0.14;
    private static final double SHADOW_Y = 0.08;
    private static final double SHADOW_SQUASH = 0.55;
    private static final double SHADOW_SPREAD = 1.25;
    /** The way to the light from a facet, and how squarely one facing it shows the stone's own tone. */
    private static final BeingPoint FACET_LIGHT = new BeingPoint(-0.6, -0.1, 0.75);
    private static final double FACET_BODY = 0.45;
    /** A face in three flat tones: how squarely it faces the light to be lit or short of shaded, and how far each tone goes. */
    private static final double FLAT_LIT = 0.7;
    private static final double FLAT_SHADED = 0.12;
    private static final double FLAT_LIGHT = 0.62;
    private static final double FLAT_SHADE = 0.8;

    private GouachePainter() {
    }

    static void paint(Graphics2D g, List<PlacedMass> placed, double facing, double radius, SceneLight light) {
        for (PlacedMass mass : placed) {
            switch (mass.part()) {
                case BeingPart.Ball ball -> ball(g, ball, mass, radius, facing, light);
                case BeingPart.Limb limb -> form(g, mass.outline(), middleOf(limb, radius), limb.color(), limb.material(),
                        limb.alpha(), mass.seed(), light);
                case BeingPart.Plate plate -> form(g, mass.outline(), middleOf(plate.middle(), radius),
                        BeingPainter.facesTheEye(plate.across(), plate.up()) ? plate.front() : plate.back(), BeingPart.Material.SOFT, 1,
                        mass.seed(), light);
                case BeingPart.Veil veil -> FlatMasses.veil(g, mass.outline(), veil, radius);
                case BeingPart.Mark mark -> FlatMasses.mark(g, mark, radius);
                case BeingPart.Facet facet -> {
                    BeingPoint normal = facet.normal();
                    if (FlatMasses.shows(normal)) {
                        FlatMasses.facet(g, mass.outline(), toneOf(facet, normal, light));
                    }
                }
                case BeingPart.Band band -> FlatMasses.band(g, band, radius);
                case BeingPart.Bend bend -> bend.limbs().forEach(limb -> form(g, BeingOutlines.bendOutline(List.of(limb), radius),
                        middleOf(limb, radius), limb.color(), limb.material(), limb.alpha(), mass.seed(), light));
                case BeingPart.Halo _ -> {
                }
            }
        }
    }

    static void shadow(Graphics2D g, Being being, double radius, SceneLight light) {
        double wide = being.shadow() * radius * SHADOW_SPREAD;
        double alpha = being.hover() > 0 ? HOVER_SHADOW_ALPHA : GROUND_SHADOW_ALPHA;
        AffineTransform before = g.getTransform();
        g.translate(radius * SHADOW_X, radius * SHADOW_Y);
        g.scale(1, SHADOW_SQUASH);
        Color dark = light.shadowOf(255);
        g.setPaint(new RadialGradientPaint(0f, 0f, (float) wide, new float[] {0f, 0.55f, 1f},
                new Color[] {BeingPainter.alpha(dark, alpha), BeingPainter.alpha(dark, alpha * 0.6), BeingPainter.alpha(dark, 0)}));
        g.fill(new Ellipse2D.Double(-wide, -wide, wide * 2, wide * 2));
        g.setTransform(before);
    }

    /** What {@link #shadow} covers. */
    static Rectangle2D shadowOf(Being being, double radius) {
        double wide = being.shadow() * radius * SHADOW_SPREAD;
        return new Rectangle2D.Double(radius * SHADOW_X - wide, radius * SHADOW_Y - wide * SHADOW_SQUASH, wide * 2,
                wide * 2 * SHADOW_SQUASH);
    }

    /** Where a limb's paint is centred, weighted toward its thicker end, and how far it reaches from there. */
    private static double[] middleOf(BeingPart.Limb limb, double radius) {
        double ax = limb.from().x() * radius;
        double ay = limb.from().screenY() * radius;
        double bx = limb.to().x() * radius;
        double by = limb.to().screenY() * radius;
        double ar = limb.fromRadius() * radius;
        double br = limb.toRadius() * radius;
        double weight = ar + br;
        double r = Math.max(Math.max(ar, br), Math.hypot(bx - ax, by - ay) / 2 + Math.min(ar, br));
        return new double[] {(ax * ar + bx * br) / weight, (ay * ar + by * br) / weight, r};
    }

    private static double[] middleOf(BeingPoint middle, double radius) {
        return new double[] {middle.x() * radius, middle.screenY() * radius, 0};
    }

    private static void ball(Graphics2D g, BeingPart.Ball ball, PlacedMass mass, double radius, double facing, SceneLight light) {
        double cx = ball.at().x() * radius;
        double cy = ball.at().screenY() * radius;
        double r = ball.radius() * radius;
        form(g, mass.outline(), new double[] {cx, cy, r}, ball.color(), ball.material(), ball.alpha(), mass.seed(), light);
        ball.face().ifPresent(face -> GouacheFace.paint(g, face, mass.outline(), cx, cy, r, ball.radius(), facing));
    }

    /** Paints one mass in its material, {@code alpha} opaque: a sheer one keeps its lit edge and glint whole. */
    private static void form(Graphics2D g, Shape shape, double[] middle, Color color, BeingPart.Material material, double alpha,
            long seed, SceneLight light) {
        if (material == BeingPart.Material.SHEER) {
            sheer(g, shape, middle, color, alpha, seed, light);
            return;
        }
        Composite composite = g.getComposite();
        if (alpha < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.clamp(alpha, 0, 1)));
        }
        gouache(g, shape, middle, color, material, seed, light);
        g.setComposite(composite);
    }

    /**
     * A see-through mass: a pale tone {@code alpha} opaque with one plane of shade, then at full strength a lit edge
     * toward the light, a faint shaded one, a glint and a small dab of light thrown back from below.
     */
    private static void sheer(Graphics2D g, Shape shape, double[] middle, Color color, double alpha, long seed,
            SceneLight light) {
        double cx = middle[0];
        double cy = middle[1];
        Rectangle2D around = shape.getBounds2D();
        double r = middle[2] > 0 ? middle[2] : Math.max(around.getWidth(), around.getHeight()) / 2;
        Tones tones = light.on(Tones.of(color));
        Color lit = BeingPainter.mix(color, tones.highlight(), 0.8);
        Color shade = tones.shade();
        long dabSeed = seed * 31 + 17;
        Shape clip = g.getClip();
        g.clip(shape);
        g.setColor(BeingPainter.alpha(color, alpha));
        g.fill(shape);
        g.setColor(BeingPainter.alpha(shade, alpha * 0.6));
        g.fill(outside(blob(cx - r * 0.25, cy - r * 0.3, r * 1.05, r * 1.05, dabSeed, 0, 0.05), around));
        double rim = Math.max(0.6, r * 0.1);
        g.setColor(BeingPainter.alpha(lit, 0.75));
        g.fill(outside(moved(shape, rim, rim), around));
        g.setColor(BeingPainter.alpha(shade, 0.3));
        g.fill(outside(moved(shape, -rim * 0.7, -rim * 0.7), around));
        g.setColor(BeingPainter.alpha(BeingPainter.mix(lit, Color.WHITE, 0.5), 0.85));
        g.fill(blob(cx - r * 0.38, cy - r * 0.42, r * 0.2, r * 0.13, dabSeed, 2, 0.1));
        g.setColor(BeingPainter.alpha(lit, 0.45));
        g.fill(blob(cx + r * 0.3, cy + r * 0.36, r * 0.13, r * 0.07, dabSeed, 4, 0.1));
        g.setClip(clip);
    }

    /** How squarely a face turned to {@code normal} faces the light: 1 straight at it, 0 along it, below 0 off it. */
    private static double litShare(BeingPoint normal) {
        return (normal.x() * FACET_LIGHT.x() + normal.y() * FACET_LIGHT.y() + normal.z() * FACET_LIGHT.z())
                / (normal.length() * FACET_LIGHT.length());
    }

    /** Whether {@code facet}, as it stands, shows its colour's shaded tone when it is flat. */
    static boolean isShaded(BeingPart.Facet facet) {
        return litShare(facet.normal()) <= FLAT_SHADED;
    }

    /** The tone {@code facet} shows, its outer side facing {@code normal}. */
    static Color toneOf(BeingPart.Facet facet, BeingPoint normal, SceneLight light) {
        Color tone = facet.color();
        if (facet.finish() == BeingPart.Facet.Finish.SHINING) {
            return tone;
        }
        double lit = litShare(normal);
        Tones tones = light.on(Tones.of(tone));
        if (facet.finish() == BeingPart.Facet.Finish.LIT) {
            return BeingPainter.mix(tone, tones.highlight(), FLAT_LIGHT);
        }
        if (facet.finish() == BeingPart.Facet.Finish.FLAT) {
            return lit > FLAT_LIT ? BeingPainter.mix(tone, tones.highlight(), FLAT_LIGHT)
                    : lit > FLAT_SHADED ? tone : BeingPainter.mix(tone, tones.shade(), FLAT_SHADE);
        }
        return lit > FACET_BODY ? BeingPainter.mix(tone, tones.highlight(), (lit - FACET_BODY) / (1 - FACET_BODY))
                : BeingPainter.mix(tone, tones.shade(), FACET_BODY - lit);
    }

    /**
     * Paints one mass as gouache round its middle ({@code middle}: x, y and how far it reaches): its colour, two planes
     * of shade toward the bottom right, two of light toward the top left, a few dabs that follow its roundness, and a
     * lit and a shaded edge. Every plane is flat.
     */
    private static void gouache(Graphics2D g, Shape shape, double[] middle, Color color, BeingPart.Material material, long seed,
            SceneLight light) {
        g.setColor(color);
        g.fill(shape);
        if (material == BeingPart.Material.LAMP) {
            return;
        }
        double cx = middle[0];
        double cy = middle[1];
        double r = middle[2] > 0 ? middle[2] : Math.max(shape.getBounds2D().getWidth(), shape.getBounds2D().getHeight()) / 2;
        Tones tones = light.on(Tones.of(color));
        Color lit = BeingPainter.mix(color, tones.highlight(), 0.8);
        Color shade = tones.shade();
        long dabSeed = seed * 31 + 17;
        int k = 0;
        Shape clip = g.getClip();
        g.clip(shape);
        Rectangle2D around = shape.getBounds2D();
        g.setColor(BeingPainter.alpha(shade, 0.5));
        g.fill(outside(blob(cx - r * 0.2, cy - r * 0.27, r, r, dabSeed, k, 0.05), around));
        k += 2;
        g.setColor(BeingPainter.alpha(shade, 0.42));
        g.fill(outside(blob(cx - r * 0.42, cy - r * 0.54, r * 1.27, r * 1.27, dabSeed, k, 0.05), around));
        k += 2;
        g.setColor(BeingPainter.alpha(lit, 0.42));
        g.fill(blob(cx - r * 0.3, cy - r * 0.38, r * 0.54, r * 0.45, dabSeed, k, 0.09));
        k += 2;
        g.setColor(BeingPainter.alpha(lit, 0.5));
        g.fill(blob(cx - r * 0.4, cy - r * 0.48, r * 0.26, r * 0.2, dabSeed, k, 0.12));
        k += 2;

        int dabs = material == BeingPart.Material.STONE ? STONE_DABS : SOFT_DABS;
        for (int i = 0; i < dabs; i++) {
            double from = BeingPainter.unit(dabSeed, k++) * 360;
            double sweep = 26 + BeingPainter.unit(dabSeed, k++) * 44;
            double ring = r * (0.3 + BeingPainter.unit(dabSeed, k++) * 0.6);
            double width = r * (0.12 + BeingPainter.unit(dabSeed, k++) * 0.1);
            double middleAngle = Math.toRadians(from + sweep / 2);
            // An arc's angle runs anticlockwise on the screen; the light is up and to the left.
            boolean lightSide = Math.cos(middleAngle) * -0.6 + -Math.sin(middleAngle) * -0.75 > 0.1;
            Color dab = lightSide ? BeingPainter.mix(lit, light.key(), 0.25) : BeingPainter.mix(shade, light.shadow(), 0.2);
            g.setColor(BeingPainter.alpha(dab, lightSide ? 0.34 : 0.3));
            g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(cx - ring, cy - ring, ring * 2, ring * 2, from, sweep, Arc2D.OPEN));
        }

        double rim = Math.max(0.6, r * 0.11);
        g.setColor(BeingPainter.alpha(lit, 0.5));
        g.fill(outside(moved(shape, rim, rim), around));
        g.setColor(BeingPainter.alpha(shade, 0.4));
        g.fill(outside(moved(shape, -rim, -rim), around));
        g.setClip(clip);
    }

    /** Everything round {@code shape} within {@code around} grown a little: filled under a clip, the clip minus it. */
    static Shape outside(Shape shape, Rectangle2D around) {
        Path2D.Double rest = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        double margin = Math.max(around.getWidth(), around.getHeight());
        rest.append(new Rectangle2D.Double(around.getX() - margin, around.getY() - margin, around.getWidth() + margin * 2,
                around.getHeight() + margin * 2), false);
        rest.append(shape, false);
        return rest;
    }

    private static Shape moved(Shape shape, double dx, double dy) {
        return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(shape);
    }

    /** An uneven round patch of paint. */
    private static Shape blob(double cx, double cy, double rx, double ry, long seed, int k, double wobble) {
        double p1 = BeingPainter.unit(seed, k) * BeingOutlines.TAU;
        double p2 = BeingPainter.unit(seed, k + 1) * BeingOutlines.TAU;
        List<double[]> points = new ArrayList<>(BeingOutlines.ROUND);
        for (int i = 0; i < BeingOutlines.ROUND; i++) {
            double a = BeingOutlines.TAU * i / BeingOutlines.ROUND;
            double lumpy = 1 + wobble * (Math.sin(2 * a + p1) + Math.sin(3 * a + p2));
            points.add(new double[] {cx + rx * lumpy * Math.cos(a), cy + ry * lumpy * Math.sin(a)});
        }
        return BeingOutlines.smooth(points);
    }
}
