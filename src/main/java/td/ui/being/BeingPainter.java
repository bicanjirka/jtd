package td.ui.being;

import td.ui.paint.BoardProjection;
import td.ui.paint.ColorAlpha;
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
import java.util.Comparator;
import java.util.List;

/**
 * Paints a being as gouache, in the board's projection with the light from the top left: each mass filled in its
 * colour, two flat planes of shade toward the bottom right and two of light toward the top left, a few brush dabs that
 * follow its roundness, a lit and a shaded edge; a face on a head; a soft shadow under it and a halo round each light.
 * Nothing here is a gradient but the shadow and the halos. Every measure is in board pixels round the being's ground
 * centre; whatever varies between masses is a function of a seed, so a picture is the same every time it is drawn.
 */
public final class BeingPainter {

    /** How far up the screen a height shows, as a share of itself. */
    public static final double LIFT = BoardProjection.LIFT;
    private static final double VIEW_LENGTH = Math.hypot(LIFT, 1);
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
    /** How far round the head a slit runs past each eye, in eye spreads, and in how many steps either side. */
    private static final double SLIT_REACH = 1.35;
    private static final int SLIT_STEPS = 8;
    /** Below this, a mark's surface is turned too far from the eye to show it. */
    private static final double MARK_SEEN = 0.08;
    /** A mark is sorted just in front of the nearest point it is painted through, so its own surface never covers it. */
    private static final double MARK_LEAD = 0.05;
    /** The way to the light from a facet, and how squarely one facing it shows the stone's own tone. */
    private static final BeingPoint FACET_LIGHT = new BeingPoint(-0.6, -0.1, 0.75);
    private static final double FACET_BODY = 0.45;
    private static final float FACET_EDGE = 0.5f;
    /** A face in three flat tones: how squarely it faces the light to be lit or short of shaded, and how far each tone goes. */
    private static final double FLAT_LIT = 0.7;
    private static final double FLAT_SHADED = 0.12;
    private static final double FLAT_LIGHT = 0.62;
    private static final double FLAT_SHADE = 0.8;

    private BeingPainter() {
    }

    /** A mass placed for this picture: the part turned and raised, its outline on the screen, its seed and depth. */
    private record Placed(BeingPart part, Shape outline, long seed, double depth) {
    }

    /** The masses of {@code being} turned to {@code facing}, back to front. */
    private static List<Placed> placed(Being being, double facing, double radius, long seed) {
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        List<BeingPart> parts = being.painted();
        List<Placed> placed = new ArrayList<>(parts.size());
        for (int i = 0; i < parts.size(); i++) {
            BeingPart part = parts.get(i).turned(cos, sin, being.hover());
            long partSeed = seed * 104_729L + 7919L * (i + 1);
            placed.add(new Placed(part, BeingOutlines.outline(part, radius, facing, partSeed), partSeed, depth(part)));
        }
        placed.sort(Comparator.comparingDouble(Placed::depth));
        return placed;
    }

    /** Paints {@code being} facing {@code facing} on its ground centre at the origin, a body radius {@code radius}. */
    public static void paint(Graphics2D g, Being being, double facing, double radius, SceneLight light, long seed) {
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
                case BeingPart.Facet facet -> facet(g, facet, mass.outline(), light);
                case BeingPart.Halo _ -> {
                }
            }
        }
        for (Placed mass : placed) {
            switch (mass.part()) {
                case BeingPart.Halo halo -> glow(g, halo.at().x() * radius, halo.at().screenY() * radius, halo.radius() * radius,
                        halo.color(), halo.alpha());
                case BeingPart.Ball _, BeingPart.Limb _, BeingPart.Plate _, BeingPart.Veil _, BeingPart.Mark _,
                     BeingPart.Facet _ -> {
                }
            }
        }
    }

    /** Everything {@code being} covers facing {@code facing}, as one path through all its masses: to be measured. */
    public static Shape silhouette(Being being, double facing, double radius, long seed) {
        Path2D.Double all = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (Placed mass : placed(being, facing, radius, seed)) {
            if (mass.outline() != null) {
                all.append(mass.outline(), false);
            }
        }
        return all;
    }

    /**
     * What {@code being} covers facing {@code facing}, in as few shapes as can be filled one after another: one of all the
     * masses that run the same way round, and each other mass alone, since in one fill it would be cut out of the rest.
     */
    static List<Shape> fills(Being being, double facing, double radius, long seed) {
        Path2D.Double together = new Path2D.Double(Path2D.WIND_NON_ZERO);
        List<Shape> fills = new ArrayList<>();
        for (Placed mass : placed(being, facing, radius, seed)) {
            if (mass.outline() == null) {
                continue;
            }
            if (BeingOutlines.runsOneWay(mass.part(), mass.outline())) {
                together.append(mass.outline(), false);
            } else {
                fills.add(mass.outline());
            }
        }
        if (together.getCurrentPoint() != null) {
            fills.add(together);
        }
        return fills;
    }

    /** What a picture of {@code being} must hold: its silhouette, its shadow and its halos. */
    public static Rectangle2D bounds(Being being, Shape silhouette, double facing, double radius) {
        Rectangle2D reach = silhouette.getBounds2D();
        double wide = shadowWidth(being, radius);
        reach.add(new Rectangle2D.Double(radius * SHADOW_X - wide, radius * SHADOW_Y - wide * SHADOW_SQUASH, wide * 2,
                wide * 2 * SHADOW_SQUASH));
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        for (BeingPart part : being.painted()) {
            switch (part.turned(cos, sin, being.hover())) {
                case BeingPart.Halo halo -> {
                    double out = halo.radius() * radius;
                    reach.add(new Rectangle2D.Double(halo.at().x() * radius - out, halo.at().screenY() * radius - out, out * 2,
                            out * 2));
                }
                // A mark lies on a surface and so inside the silhouette, unless a picture holds marks alone.
                case BeingPart.Mark mark -> {
                    double half = Math.max(0.5, mark.width() * radius) / 2;
                    for (BeingPoint point : mark.path()) {
                        reach.add(new Rectangle2D.Double(point.x() * radius - half, point.screenY() * radius - half, half * 2,
                                half * 2));
                    }
                }
                case BeingPart.Ball _, BeingPart.Limb _, BeingPart.Plate _, BeingPart.Veil _, BeingPart.Facet _ -> {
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
    static double depth(BeingPart part) {
        return switch (part) {
            case BeingPart.Ball ball -> ball.at().y() + ball.at().z();
            case BeingPart.Limb limb -> (limb.fromRadius() * (limb.from().y() + limb.from().z())
                    + limb.toRadius() * (limb.to().y() + limb.to().z())) / (limb.fromRadius() + limb.toRadius());
            case BeingPart.Plate plate -> plate.middle().y() + plate.middle().z();
            case BeingPart.Veil veil -> veil.middle().y() + veil.middle().z();
            case BeingPart.Halo halo -> halo.at().y() + halo.at().z();
            case BeingPart.Mark mark -> mark.path().stream().mapToDouble(point -> point.y() + point.z()).max().orElse(0)
                    + MARK_LEAD;
            case BeingPart.Facet facet -> facet.middle().y() + facet.middle().z();
        };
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

    static boolean facesTheEye(BeingPoint across, BeingPoint up) {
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
        face.patch().filter(_ -> face.opening() == Face.Opening.SLIT).ifPresent(patch -> slit(g, face, patch, cx, cy, r, facing));
        face.patch().filter(_ -> face.opening() == Face.Opening.ROUND && seen(toward) > PATCH_SEEN).ifPresent(patch -> {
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

    /** A helm's slit: a dark band round the head at the height of its eyes, through both, on the side the eye sees. */
    private static void slit(Graphics2D g, Face face, Color patch, double cx, double cy, double r, double facing) {
        Face.Eyes eyes = face.eyes();
        Path2D.Double band = new Path2D.Double();
        for (int k = -SLIT_STEPS; k <= SLIT_STEPS; k++) {
            double[] at = direction(facing + SLIT_REACH * eyes.spread() * k / SLIT_STEPS, eyes.lift());
            if (seen(at) < 0) {
                continue;
            }
            double x = cx + at[0] * r;
            double y = cy + (at[1] - LIFT * at[2]) * r;
            if (band.getCurrentPoint() == null) {
                band.moveTo(x, y);
            } else {
                band.lineTo(x, y);
            }
        }
        if (band.getCurrentPoint() == null) {
            return;
        }
        g.setColor(patch);
        g.setStroke(new BasicStroke((float) (r * face.patchSize()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(band);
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
            return mix(tone, tones.highlight(), FLAT_LIGHT);
        }
        if (facet.finish() == BeingPart.Facet.Finish.FLAT) {
            return lit > FLAT_LIT ? mix(tone, tones.highlight(), FLAT_LIGHT)
                    : lit > FLAT_SHADED ? tone : mix(tone, tones.shade(), FLAT_SHADE);
        }
        return lit > FACET_BODY ? mix(tone, tones.highlight(), (lit - FACET_BODY) / (1 - FACET_BODY))
                : mix(tone, tones.shade(), FACET_BODY - lit);
    }

    /** A flat face in one tone, the lighter the squarer it faces the light, while it is turned to the eye. */
    private static void facet(Graphics2D g, BeingPart.Facet facet, Shape outline, SceneLight light) {
        BeingPoint normal = facet.normal();
        if (normal.y() * LIFT + normal.z() <= 0) {
            return;
        }
        Color tone = toneOf(facet, normal, light);
        g.setColor(tone);
        g.fill(outline);
        // Closes the hairline two faces that meet would leave between them.
        g.setStroke(new BasicStroke(FACET_EDGE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(outline);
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
        double p1 = unit(seed, k) * BeingOutlines.TAU;
        double p2 = unit(seed, k + 1) * BeingOutlines.TAU;
        List<double[]> points = new ArrayList<>(BeingOutlines.ROUND);
        for (int i = 0; i < BeingOutlines.ROUND; i++) {
            double a = BeingOutlines.TAU * i / BeingOutlines.ROUND;
            double lumpy = 1 + wobble * (Math.sin(2 * a + p1) + Math.sin(3 * a + p2));
            points.add(new double[] {cx + rx * lumpy * Math.cos(a), cy + ry * lumpy * Math.sin(a)});
        }
        return BeingOutlines.smooth(points);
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

    /** A number from 0 to 1 that only {@code seed} and {@code k} decide. */
    static double unit(long seed, int k) {
        long z = seed + (k + 1) * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z >>> 11) * 0x1.0p-53;
    }

    public static Color mix(Color from, Color to, double share) {
        double t = Math.clamp(share, 0, 1);
        return new Color((int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * t),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t));
    }

    static Color alpha(Color color, double alpha) {
        return ColorAlpha.faded(color, alpha);
    }
}
