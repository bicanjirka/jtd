package td.ui.enemy;

import td.ui.paint.BoardProjection;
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
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Paints a being as gouache, in the board's projection with the light from the top left: each mass filled in its
 * colour, two flat planes of shade toward the bottom right and two of light toward the top left, a few brush dabs that
 * follow its roundness, a lit and a shaded edge; a face on a head; a soft shadow under it and a halo round each light.
 * Nothing here is a gradient but the shadow and the halos. Every measure is in board pixels round the being's ground
 * centre; whatever varies between masses is a function of a seed, so a picture is the same every time it is drawn.
 */
final class BeingPainter {

    /** How far up the screen a height shows, as a share of itself. */
    static final double LIFT = BoardProjection.LIFT;
    private static final double VIEW_LENGTH = Math.hypot(LIFT, 1);
    /** How many points go round a mass's outline before it is smoothed. */
    private static final int ROUND = 28;
    private static final double TAU = 2 * Math.PI;
    private static final double SOFT_WOBBLE = 0.025;
    private static final double STONE_WOBBLE = 0.075;
    private static final int SOFT_DABS = 5;
    private static final int STONE_DABS = 7;
    private static final double GROUND_SHADOW_ALPHA = 0.6;
    private static final double HOVER_SHADOW_ALPHA = 0.32;
    /** The shadow falls a little right of and below the feet, squashed flat on the ground. */
    private static final double SHADOW_X = 0.14;
    private static final double SHADOW_Y = 0.08;
    private static final double SHADOW_SQUASH = 0.55;
    private static final double SHADOW_SPREAD = 1.25;
    private static final Color BROW = new Color(0, 0, 0, 80);
    private static final Color GLINT = new Color(255, 255, 255, 235);
    private static final Color WING_RIM = new Color(255, 255, 255, 150);
    /** Below this, an eye or a patch is turned too far from the eye to show. */
    private static final double EYE_SEEN = 0.15;
    private static final double PATCH_SEEN = -0.22;
    /** Below this, a mark's surface is turned too far from the eye to show it. */
    private static final double MARK_SEEN = 0.08;
    /** A mark is sorted just in front of the nearest point it is painted through, so its own surface never covers it. */
    private static final double MARK_LEAD = 0.05;

    private BeingPainter() {
    }

    /** A mass placed for this picture: the part turned and raised, its outline on the screen, its seed and depth. */
    private record Placed(BeingPart part, Shape outline, long seed, double depth) {
    }

    /** The masses of {@code being} turned to {@code facing}, back to front. */
    private static List<Placed> placed(Being being, double facing, double radius, long seed) {
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        List<Placed> placed = new ArrayList<>(being.parts().size());
        for (int i = 0; i < being.parts().size(); i++) {
            BeingPart part = being.parts().get(i).turned(cos, sin, being.hover());
            long partSeed = seed * 104_729L + 7919L * (i + 1);
            placed.add(new Placed(part, outline(part, radius, facing, partSeed), partSeed, depth(part)));
        }
        placed.sort(Comparator.comparingDouble(Placed::depth));
        return placed;
    }

    /** Paints {@code being} facing {@code facing} on its ground centre at the origin, a body radius {@code radius}. */
    static void paint(Graphics2D g, Being being, double facing, double radius, SceneLight light, long seed) {
        shadow(g, being, radius, light);
        List<Placed> placed = placed(being, facing, radius, seed);
        for (Placed mass : placed) {
            switch (mass.part()) {
                case BeingPart.Ball ball -> ball(g, ball, mass, radius, facing, light);
                case BeingPart.Limb limb -> form(g, mass.outline(), middleOf(limb, radius), limb.color(), limb.material(),
                        limb.alpha(), mass.seed(), light);
                case BeingPart.Plate plate -> form(g, mass.outline(), middleOf(plate.middle(), radius),
                        facesTheEye(plate.across(), plate.up()) ? plate.front() : plate.back(), BeingPart.Material.SOFT, 1,
                        mass.seed(), light);
                case BeingPart.Veil veil -> veil(g, mass.outline(), veil, radius);
                case BeingPart.Mark mark -> mark(g, mark, radius);
                case BeingPart.Halo _ -> {
                }
            }
        }
        for (Placed mass : placed) {
            switch (mass.part()) {
                case BeingPart.Halo halo -> glow(g, halo.at().x() * radius, halo.at().screenY() * radius, halo.radius() * radius,
                        halo.color(), halo.alpha());
                case BeingPart.Ball _, BeingPart.Limb _, BeingPart.Plate _, BeingPart.Veil _, BeingPart.Mark _ -> {
                }
            }
        }
    }

    /** Everything {@code being} covers facing {@code facing}, as one outline filled by the non-zero rule. */
    static Shape silhouette(Being being, double facing, double radius, long seed) {
        Path2D.Double all = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (Placed mass : placed(being, facing, radius, seed)) {
            if (mass.outline() != null) {
                all.append(mass.outline(), false);
            }
        }
        return all;
    }

    /** What a picture of {@code being} must hold: its silhouette, its shadow and its halos. */
    static Rectangle2D bounds(Being being, Shape silhouette, double facing, double radius) {
        Rectangle2D reach = silhouette.getBounds2D();
        double wide = shadowWidth(being, radius);
        reach.add(new Rectangle2D.Double(radius * SHADOW_X - wide, radius * SHADOW_Y - wide * SHADOW_SQUASH, wide * 2,
                wide * 2 * SHADOW_SQUASH));
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        for (BeingPart part : being.parts()) {
            switch (part.turned(cos, sin, being.hover())) {
                case BeingPart.Halo halo -> {
                    double out = halo.radius() * radius;
                    reach.add(new Rectangle2D.Double(halo.at().x() * radius - out, halo.at().screenY() * radius - out, out * 2,
                            out * 2));
                }
                case BeingPart.Ball _, BeingPart.Limb _, BeingPart.Plate _, BeingPart.Veil _, BeingPart.Mark _ -> {
                }
            }
        }
        return reach;
    }

    private static double shadowWidth(Being being, double radius) {
        return being.shadow() * radius * SHADOW_SPREAD;
    }

    private static void shadow(Graphics2D g, Being being, double radius, SceneLight light) {
        double wide = shadowWidth(being, radius);
        double alpha = being.hover() > 0 ? HOVER_SHADOW_ALPHA : GROUND_SHADOW_ALPHA;
        AffineTransform before = g.getTransform();
        g.translate(radius * SHADOW_X, radius * SHADOW_Y);
        g.scale(1, SHADOW_SQUASH);
        Color dark = light.shadowOf(255);
        g.setPaint(new RadialGradientPaint(0f, 0f, (float) wide, new float[] {0f, 0.55f, 1f},
                new Color[] {alpha(dark, alpha), alpha(dark, alpha * 0.6), alpha(dark, 0)}));
        g.fill(new Ellipse2D.Double(-wide, -wide, wide * 2, wide * 2));
        g.setTransform(before);
    }

    /** Nearer the eye is later: further down the board, or higher. */
    private static double depth(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> ball.at().y() + ball.at().z();
            case BeingPart.Limb limb -> (limb.fromRadius() * (limb.from().y() + limb.from().z())
                    + limb.toRadius() * (limb.to().y() + limb.to().z())) / (limb.fromRadius() + limb.toRadius());
            case BeingPart.Plate plate -> plate.middle().y() + plate.middle().z();
            case BeingPart.Veil veil -> veil.middle().y() + veil.middle().z();
            case BeingPart.Halo halo -> halo.at().y() + halo.at().z();
            case BeingPart.Mark mark -> mark.path().stream().mapToDouble(point -> point.y() + point.z()).max().orElse(0)
                    + MARK_LEAD;
        };
    }

    /** A mass's outline on the screen; none for a halo, which is light, or a mark, which lies on a mass. */
    private static Shape outline(BeingPart part, double radius, double facing, long seed) {
        return switch (part) {
            case BeingPart.Ball ball -> ballOutline(ball, radius, facing, seed);
            case BeingPart.Limb limb -> limbOutline(limb, radius);
            case BeingPart.Plate plate -> ovalOutline(plate.middle(), plate.across(), plate.up(), plate.squareness(), radius);
            case BeingPart.Veil veil -> ovalOutline(veil.middle(), veil.across(), veil.up(), 1, radius);
            case BeingPart.Halo _, BeingPart.Mark _ -> null;
        };
    }

    private static Shape ballOutline(BeingPart.Ball ball, double radius, double facing, long seed) {
        double cx = ball.at().x() * radius;
        double cy = ball.at().screenY() * radius;
        double r = ball.radius() * radius;
        boolean stone = ball.material() == BeingPart.Material.STONE;
        double wobble = switch (ball.material()) {
            case SOFT -> SOFT_WOBBLE;
            case STONE -> STONE_WOBBLE;
            case LAMP, SHEER -> 0;
        };
        // A stone's lumps turn with it; a soft mass's wobble stays put, as paint on a picture would.
        double turn = stone ? facing : 0;
        double p1 = unit(seed, 0) * TAU;
        double p2 = unit(seed, 1) * TAU;
        double p3 = unit(seed, 2) * TAU;
        List<double[]> points = new ArrayList<>(ROUND);
        for (int i = 0; i < ROUND; i++) {
            double a = TAU * i / ROUND;
            double lumpy = Math.sin(2 * (a - turn) + p1) + 0.7 * Math.sin(3 * (a - turn) + p2)
                    + (stone ? 0.8 * Math.sin(5 * (a - turn) + p3) : 0);
            double rr = r * (1 + wobble * lumpy);
            points.add(new double[] {cx + rr * Math.cos(a), cy + rr * Math.sin(a)});
        }
        Shape whole = smooth(points);
        return ball.bite().<Shape>map(bite -> {
            double bx = bite.at().x() * radius;
            double by = bite.at().screenY() * radius;
            double br = bite.radius() * radius;
            Area left = new Area(whole);
            left.subtract(new Area(new Ellipse2D.Double(bx - br, by - br, br * 2, br * 2)));
            return left;
        }).orElse(whole);
    }

    private static Shape limbOutline(BeingPart.Limb limb, double radius) {
        double ax = limb.from().x() * radius;
        double ay = limb.from().screenY() * radius;
        double bx = limb.to().x() * radius;
        double by = limb.to().screenY() * radius;
        double ar = limb.fromRadius() * radius;
        double br = limb.toRadius() * radius;
        List<double[]> points = new ArrayList<>(ROUND * 2);
        for (int i = 0; i < ROUND; i++) {
            double a = TAU * i / ROUND;
            points.add(new double[] {ax + ar * Math.cos(a), ay + ar * Math.sin(a)});
            points.add(new double[] {bx + br * Math.cos(a), by + br * Math.sin(a)});
        }
        return smooth(hull(points));
    }

    private static Shape ovalOutline(BeingPoint middle, BeingPoint across, BeingPoint up, double squareness, double radius) {
        List<double[]> points = new ArrayList<>(ROUND);
        for (int i = 0; i < ROUND; i++) {
            double a = TAU * i / ROUND;
            double c = Math.signum(Math.cos(a)) * Math.pow(Math.abs(Math.cos(a)), squareness);
            double s = Math.signum(Math.sin(a)) * Math.pow(Math.abs(Math.sin(a)), squareness);
            double px = middle.x() + across.x() * c + up.x() * s;
            double py = middle.y() + across.y() * c + up.y() * s;
            double pz = middle.z() + across.z() * c + up.z() * s;
            points.add(new double[] {px * radius, (py - LIFT * pz) * radius});
        }
        return smooth(points);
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

    private static boolean facesTheEye(BeingPoint across, BeingPoint up) {
        double normalY = across.z() * up.x() - across.x() * up.z();
        double normalZ = across.x() * up.y() - across.y() * up.x();
        return normalY * LIFT + normalZ >= 0;
    }

    private static void ball(Graphics2D g, BeingPart.Ball ball, Placed mass, double radius, double facing, SceneLight light) {
        double cx = ball.at().x() * radius;
        double cy = ball.at().screenY() * radius;
        double r = ball.radius() * radius;
        form(g, mass.outline(), new double[] {cx, cy, r}, ball.color(), ball.material(), ball.alpha(), mass.seed(), light);
        ball.face().ifPresent(face -> face(g, face, mass.outline(), cx, cy, r, ball.radius(), facing));
    }

    private static void face(Graphics2D g, Face face, Shape head, double cx, double cy, double r, double share, double facing) {
        double[] toward = direction(facing, 0.1);
        Shape clip = g.getClip();
        g.clip(head);
        face.patch().filter(_ -> seen(toward) > PATCH_SEEN).ifPresent(patch -> {
            double px = cx + toward[0] * r * 0.5;
            double py = cy + (toward[1] - LIFT * toward[2]) * r * 0.5;
            double pr = r * face.patchSize();
            Ellipse2D opening = new Ellipse2D.Double(px - pr, py - pr, pr * 2, pr * 2);
            g.setColor(patch);
            g.fill(opening);
            // The hood's own shadow across the top of its opening.
            Shape inner = g.getClip();
            g.clip(opening);
            g.setColor(BROW);
            g.fill(outside(new Ellipse2D.Double(px - pr * 0.78, py - pr * 0.7, pr * 2, pr * 2), opening.getBounds2D()));
            g.setClip(inner);
        });
        Face.Eyes eyes = face.eyes();
        for (int side = -1; side <= 1; side += 2) {
            double[] at = direction(facing + side * eyes.spread(), eyes.lift());
            double seen = seen(at);
            if (seen < EYE_SEEN) {
                continue;
            }
            double ex = cx + at[0] * r * 0.96;
            double ey = cy + (at[1] - LIFT * at[2]) * r * 0.96;
            double wide = eyes.size() * r / share;
            double tall = wide * Math.clamp(0.5 + seen, 0.5, 1.05);
            if (eyes.glowing()) {
                glow(g, ex, ey, wide * 2.4, eyes.color(), 0.4);
            }
            g.setColor(eyes.color());
            g.fill(new Ellipse2D.Double(ex - wide, ey - tall, wide * 2, tall * 2));
            if (!eyes.glowing()) {
                double glint = wide * 0.4;
                g.setColor(GLINT);
                g.fill(new Ellipse2D.Double(ex - wide * 0.45 - glint / 2, ey - tall * 0.5 - glint / 2, glint * 1.3, glint * 1.3));
            }
        }
        g.setClip(clip);
    }

    private static void veil(Graphics2D g, Shape shape, BeingPart.Veil veil, double radius) {
        Composite composite = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.clamp(veil.alpha(), 0, 1)));
        g.setColor(veil.color());
        g.fill(shape);
        double r = Math.max(veil.across().length(), veil.up().length()) * radius;
        g.setColor(WING_RIM);
        g.setStroke(new BasicStroke((float) Math.max(0.6, r * 0.08), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
        g.setComposite(composite);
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
        Color lit = mix(color, tones.highlight(), 0.8);
        Color shade = tones.shade();
        long dabSeed = seed * 31 + 17;
        Shape clip = g.getClip();
        g.clip(shape);
        g.setColor(alpha(color, alpha));
        g.fill(shape);
        g.setColor(alpha(shade, alpha * 0.6));
        g.fill(outside(blob(cx - r * 0.25, cy - r * 0.3, r * 1.05, r * 1.05, dabSeed, 0, 0.05), around));
        double rim = Math.max(0.6, r * 0.1);
        g.setColor(alpha(lit, 0.75));
        g.fill(outside(moved(shape, rim, rim), around));
        g.setColor(alpha(shade, 0.3));
        g.fill(outside(moved(shape, -rim * 0.7, -rim * 0.7), around));
        g.setColor(alpha(mix(lit, Color.WHITE, 0.5), 0.85));
        g.fill(blob(cx - r * 0.38, cy - r * 0.42, r * 0.2, r * 0.13, dabSeed, 2, 0.1));
        g.setColor(alpha(lit, 0.45));
        g.fill(blob(cx + r * 0.3, cy + r * 0.36, r * 0.13, r * 0.07, dabSeed, 4, 0.1));
        g.setClip(clip);
    }

    /** A flat mark on a surface, in one tone, while its surface faces the eye. */
    private static void mark(Graphics2D g, BeingPart.Mark mark, double radius) {
        BeingPoint normal = mark.normal();
        if ((normal.y() * LIFT + normal.z()) / (normal.length() * VIEW_LENGTH) < MARK_SEEN) {
            return;
        }
        Path2D.Double line = new Path2D.Double();
        for (BeingPoint point : mark.path()) {
            if (line.getCurrentPoint() == null) {
                line.moveTo(point.x() * radius, point.screenY() * radius);
            } else {
                line.lineTo(point.x() * radius, point.screenY() * radius);
            }
        }
        g.setColor(mark.color());
        g.setStroke(new BasicStroke((float) Math.max(0.5, mark.width() * radius), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(line);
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
        Color lit = mix(color, tones.highlight(), 0.8);
        Color shade = tones.shade();
        long dabSeed = seed * 31 + 17;
        int k = 0;
        Shape clip = g.getClip();
        g.clip(shape);
        Rectangle2D around = shape.getBounds2D();
        g.setColor(alpha(shade, 0.5));
        g.fill(outside(blob(cx - r * 0.2, cy - r * 0.27, r, r, dabSeed, k, 0.05), around));
        k += 2;
        g.setColor(alpha(shade, 0.42));
        g.fill(outside(blob(cx - r * 0.42, cy - r * 0.54, r * 1.27, r * 1.27, dabSeed, k, 0.05), around));
        k += 2;
        g.setColor(alpha(lit, 0.42));
        g.fill(blob(cx - r * 0.3, cy - r * 0.38, r * 0.54, r * 0.45, dabSeed, k, 0.09));
        k += 2;
        g.setColor(alpha(lit, 0.5));
        g.fill(blob(cx - r * 0.4, cy - r * 0.48, r * 0.26, r * 0.2, dabSeed, k, 0.12));
        k += 2;

        int dabs = material == BeingPart.Material.STONE ? STONE_DABS : SOFT_DABS;
        for (int i = 0; i < dabs; i++) {
            double from = unit(dabSeed, k++) * 360;
            double sweep = 26 + unit(dabSeed, k++) * 44;
            double ring = r * (0.3 + unit(dabSeed, k++) * 0.6);
            double width = r * (0.12 + unit(dabSeed, k++) * 0.1);
            double middleAngle = Math.toRadians(from + sweep / 2);
            // An arc's angle runs anticlockwise on the screen; the light is up and to the left.
            boolean lightSide = Math.cos(middleAngle) * -0.6 + -Math.sin(middleAngle) * -0.75 > 0.1;
            Color dab = lightSide ? mix(lit, light.key(), 0.25) : mix(shade, light.shadow(), 0.2);
            g.setColor(alpha(dab, lightSide ? 0.34 : 0.3));
            g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(cx - ring, cy - ring, ring * 2, ring * 2, from, sweep, Arc2D.OPEN));
        }

        double rim = Math.max(0.6, r * 0.11);
        g.setColor(alpha(lit, 0.5));
        g.fill(outside(moved(shape, rim, rim), around));
        g.setColor(alpha(shade, 0.4));
        g.fill(outside(moved(shape, -rim, -rim), around));
        g.setClip(clip);
    }

    /** Everything round {@code shape} within {@code around} grown a little: filled under a clip, the clip minus it. */
    private static Shape outside(Shape shape, Rectangle2D around) {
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
        double p1 = unit(seed, k) * TAU;
        double p2 = unit(seed, k + 1) * TAU;
        List<double[]> points = new ArrayList<>(ROUND);
        for (int i = 0; i < ROUND; i++) {
            double a = TAU * i / ROUND;
            double lumpy = 1 + wobble * (Math.sin(2 * a + p1) + Math.sin(3 * a + p2));
            points.add(new double[] {cx + rx * lumpy * Math.cos(a), cy + ry * lumpy * Math.sin(a)});
        }
        return smooth(points);
    }

    static void glow(Graphics2D g, double x, double y, double radius, Color color, double strength) {
        if (radius <= 0) {
            return;
        }
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) radius, new float[] {0f, 1f},
                new Color[] {alpha(color, strength), alpha(color, 0)}));
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    /** A unit direction {@code lift} radians above the ground, turned {@code yaw} in plan. */
    private static double[] direction(double yaw, double lift) {
        return new double[] {Math.cos(yaw) * Math.cos(lift), Math.sin(yaw) * Math.cos(lift), Math.sin(lift)};
    }

    /** How squarely a direction faces the eye: one straight at it, zero edge-on, below zero turned away. */
    private static double seen(double[] direction) {
        return (direction[1] * LIFT + direction[2]) / VIEW_LENGTH;
    }

    /** A closed curve through the middles of a ring of points, rounding every corner, always wound the same way. */
    private static Shape smooth(List<double[]> ring) {
        List<double[]> points = clockwise(ring);
        Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        int n = points.size();
        double[] last = points.get(n - 1);
        double[] first = points.get(0);
        path.moveTo((last[0] + first[0]) / 2, (last[1] + first[1]) / 2);
        for (int i = 0; i < n; i++) {
            double[] p = points.get(i);
            double[] next = points.get((i + 1) % n);
            path.quadTo(p[0], p[1], (p[0] + next[0]) / 2, (p[1] + next[1]) / 2);
        }
        path.closePath();
        return path;
    }

    /** The ring as it is or reversed, so that every outline winds one way and a union of them fills without holes. */
    private static List<double[]> clockwise(List<double[]> ring) {
        double area = 0;
        for (int i = 0; i < ring.size(); i++) {
            double[] p = ring.get(i);
            double[] q = ring.get((i + 1) % ring.size());
            area += p[0] * q[1] - q[0] * p[1];
        }
        if (area >= 0) {
            return ring;
        }
        List<double[]> reversed = new ArrayList<>(ring);
        Collections.reverse(reversed);
        return reversed;
    }

    private static List<double[]> hull(List<double[]> points) {
        List<double[]> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.<double[]>comparingDouble(p -> p[0]).thenComparingDouble(p -> p[1]));
        List<double[]> out = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            int start = out.size();
            for (double[] p : sorted) {
                while (out.size() >= start + 2 && turn(out.get(out.size() - 2), out.get(out.size() - 1), p) <= 0) {
                    out.removeLast();
                }
                out.add(p);
            }
            out.removeLast();
            Collections.reverse(sorted);
        }
        return out;
    }

    private static double turn(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }

    /** A number from 0 to 1 that only {@code seed} and {@code k} decide. */
    static double unit(long seed, int k) {
        long z = seed + (k + 1) * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z >>> 11) * 0x1.0p-53;
    }

    static Color mix(Color from, Color to, double share) {
        double t = Math.clamp(share, 0, 1);
        return new Color((int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * t),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t));
    }

    static Color alpha(Color color, double alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(Math.clamp(alpha, 0, 1) * 255));
    }
}
