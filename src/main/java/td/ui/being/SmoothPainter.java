package td.ui.being;

import td.ui.paint.SceneLight;
import td.ui.paint.Tones;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Paints the masses of a being in the {@link Being.Style#SMOOTH} style, every tone flat and its edge crisp: a soft mass in
 * its own colour with one crescent of light toward the light and one of shade away from it, a stone with a lit top and a
 * shaded underside. Each tone is a smaller copy of the mass laid inside the one before it, so nothing is clipped and every
 * edge is as smooth as the outline.
 */
final class SmoothPainter {

    /** The way to the light on the screen: up and to the left. */
    private static final double LIGHT_X = -0.58;
    private static final double LIGHT_Y = -0.81;
    /** A stone is lit from nearly straight above, so its tones lie in bands. */
    private static final double TOP_X = -0.24;
    private static final double TOP_Y = -0.97;
    /** How deep the crescents of a soft mass are at their middle, in shares of how thick it is from its middle. */
    private static final double SHADE_DEEP = 0.42;
    private static final double LIGHT_DEEP = 0.2;
    /** How large a stone's own colour and its lit top are, in shares of the stone. */
    private static final double STONE_SIDE = 0.83;
    private static final double STONE_TOP = 0.62;
    /** How far a plate's lit edge reaches in. */
    private static final double PLATE_EDGE = 0.86;
    private static final double SHADE = 0.8;
    private static final double LIGHT = 0.62;
    /** How many stretches of a bend its crescents take to grow to their depth. */
    private static final double BEND_ROOT = 3;
    /** How far up a face must look to be lit, and how far down to be shaded: neither changes as the being turns. */
    private static final double STEADY_TOP = 0.3;
    private static final double STEADY_UNDER = -0.2;
    /** A see-through mass: how much of its opacity its shade adds, and how opaque its lit edge stays. */
    private static final double SHEER_SHADE = 1.5;
    private static final double SHEER_LIGHT = 0.8;
    /** What a standing being darkens under it, and the pale veil of a flying one, which a dark floor would swallow. */
    private static final double SHADOW_ALPHA = 0.42;
    private static final double SHADOW_X = 0.16;
    private static final double SHADOW_Y = 0.1;
    private static final double SQUASH = 0.55;
    private static final Color VEIL = new Color(0x6A, 0x70, 0x84);
    private static final double VEIL_ALPHA = 0.34;
    private static final double VEIL_X = 0.46;
    private static final double VEIL_Y = 0.62;

    private SmoothPainter() {
    }

    /** The three tones a mass of {@code color} is laid in. */
    private record Flats(Color shade, Color body, Color light) {

        static Flats of(Color color, SceneLight light) {
            Tones tones = light.on(Tones.of(color));
            return new Flats(BeingPainter.mix(color, tones.shade(), SHADE), color, BeingPainter.mix(color, tones.highlight(), LIGHT));
        }
    }

    /** Two places on a mass's edge: the one nearest the light and the one farthest from it, how far apart, and its thickness. */
    private record Reach(double nearX, double nearY, double farX, double farY, double wide, double thick) {

        static Reach round(double cx, double cy, double r, double toX, double toY) {
            return new Reach(cx + toX * r, cy + toY * r, cx - toX * r, cy - toY * r, 2 * r, r);
        }

        /** Of a mass swept from one round to another: where both ends reach as far, the place between them, so it never jumps. */
        static Reach swept(double[] from, double[] to) {
            double thick = Math.max(from[2], to[2]);
            double nearFrom = from[0] * LIGHT_X + from[1] * LIGHT_Y + from[2];
            double nearTo = to[0] * LIGHT_X + to[1] * LIGHT_Y + to[2];
            double farFrom = -from[0] * LIGHT_X - from[1] * LIGHT_Y + from[2];
            double farTo = -to[0] * LIGHT_X - to[1] * LIGHT_Y + to[2];
            double near = Math.clamp(0.5 + (nearTo - nearFrom) / (2 * thick), 0, 1);
            double far = Math.clamp(0.5 + (farTo - farFrom) / (2 * thick), 0, 1);
            double nearR = from[2] + (to[2] - from[2]) * near;
            double farR = from[2] + (to[2] - from[2]) * far;
            return new Reach(from[0] + (to[0] - from[0]) * near + LIGHT_X * nearR, from[1] + (to[1] - from[1]) * near + LIGHT_Y * nearR,
                    from[0] + (to[0] - from[0]) * far - LIGHT_X * farR, from[1] + (to[1] - from[1]) * far - LIGHT_Y * farR,
                    Math.max(nearFrom, nearTo) + Math.max(farFrom, farTo), thick);
        }
    }

    static void paint(Graphics2D g, List<PlacedMass> placed, double facing, double radius, SceneLight light) {
        for (PlacedMass mass : placed) {
            switch (mass.part()) {
                case BeingPart.Ball ball -> ball(g, ball, mass.outline(), radius, facing, light);
                case BeingPart.Limb limb -> limb(g, limb, mass.outline(), radius, light);
                case BeingPart.Plate plate -> plate(g, plate, mass.outline(), radius, light);
                case BeingPart.Veil veil -> FlatMasses.veil(g, mass.outline(), veil, radius);
                case BeingPart.Mark mark -> FlatMasses.mark(g, mark, radius);
                case BeingPart.Facet facet -> {
                    BeingPoint normal = facet.normal();
                    if (FlatMasses.shows(normal)) {
                        FlatMasses.facet(g, mass.outline(), toneOf(facet, normal, light));
                    }
                }
                case BeingPart.Band band -> FlatMasses.band(g, band, radius);
                case BeingPart.Bend bend -> bend(g, bend, mass.outline(), radius, light);
                case BeingPart.Halo _ -> {
                }
            }
        }
    }

    private static void ball(Graphics2D g, BeingPart.Ball ball, Shape outline, double radius, double facing, SceneLight light) {
        double cx = ball.at().x() * radius;
        double cy = ball.at().screenY() * radius;
        double r = ball.radius() * radius;
        Shape clip = g.getClip();
        Shape mass = outline;
        if (ball.bite().isPresent()) {
            // Its tones are smaller copies of the whole ball, which reach into the bite.
            g.clip(outline);
            mass = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
        }
        if (ball.material() == BeingPart.Material.STONE) {
            stone(g, mass, Reach.round(cx, cy, r, TOP_X, TOP_Y), Flats.of(ball.color(), light));
        } else {
            matter(g, mass, Reach.round(cx, cy, r, LIGHT_X, LIGHT_Y), ball.color(), ball.material(), ball.alpha(), light);
        }
        g.setClip(clip);
        ball.face().ifPresent(face -> SmoothFace.paint(g, face, outline, cx, cy, r, radius, facing));
    }

    private static void limb(Graphics2D g, BeingPart.Limb limb, Shape outline, double radius, SceneLight light) {
        double[] from = {limb.from().x() * radius, limb.from().screenY() * radius, limb.fromRadius() * radius};
        double[] to = {limb.to().x() * radius, limb.to().screenY() * radius, limb.toRadius() * radius};
        matter(g, outline, Reach.swept(from, to), limb.color(), limb.material(), limb.alpha(), light);
    }

    private static void matter(Graphics2D g, Shape mass, Reach reach, Color color, BeingPart.Material material, double alpha,
            SceneLight light) {
        switch (material) {
            case LAMP -> filled(g, mass, color, alpha);
            case SOFT, STONE -> soft(g, mass, reach, Flats.of(color, light));
            case SHEER -> sheer(g, mass, reach, Flats.of(color, light), alpha);
        }
    }

    /** Its shade, over it all but a crescent away from the light its lit tone, over that all but one toward it its own. */
    private static void soft(Graphics2D g, Shape mass, Reach reach, Flats tones) {
        AffineTransform litPart = litPart(reach);
        g.setColor(tones.shade());
        g.fill(mass);
        g.setColor(tones.light());
        g.fill(litPart.createTransformedShape(mass));
        g.setColor(tones.body());
        g.fill(ownPart(reach, litPart).createTransformedShape(mass));
    }

    private static AffineTransform litPart(Reach reach) {
        return shrunk(1 - SHADE_DEEP * reach.thick() / reach.wide(), reach.nearX(), reach.nearY());
    }

    private static AffineTransform ownPart(Reach reach, AffineTransform litPart) {
        double[] far = {reach.farX(), reach.farY()};
        litPart.transform(far, 0, far, 0, 1);
        double wide = reach.wide() * litPart.getScaleX();
        AffineTransform own = shrunk(1 - LIGHT_DEEP * reach.thick() / wide, far[0], far[1]);
        own.concatenate(litPart);
        return own;
    }

    /** The same three tones side by side, none over another, so the ground shows through each alike. */
    private static void sheer(Graphics2D g, Shape mass, Reach reach, Flats tones, double alpha) {
        AffineTransform litPart = litPart(reach);
        Shape lit = litPart.createTransformedShape(mass);
        Shape own = ownPart(reach, litPart).createTransformedShape(mass);
        filled(g, between(mass, lit), tones.shade(), Math.min(1, alpha * SHEER_SHADE));
        filled(g, between(lit, own), tones.light(), SHEER_LIGHT);
        filled(g, own, tones.body(), alpha);
    }

    /** A stone: its shaded underside, over it its own colour, over that its lit top, each reaching its top. */
    private static void stone(Graphics2D g, Shape mass, Reach reach, Flats tones) {
        g.setColor(tones.shade());
        g.fill(mass);
        g.setColor(tones.body());
        g.fill(shrunk(STONE_SIDE, reach.nearX(), reach.nearY()).createTransformedShape(mass));
        g.setColor(tones.light());
        g.fill(shrunk(STONE_TOP, reach.nearX(), reach.nearY()).createTransformedShape(mass));
    }

    /** A plate: hard, so its one tone stays as it turns, with a lit edge. */
    private static void plate(Graphics2D g, BeingPart.Plate plate, Shape outline, double radius, SceneLight light) {
        Flats tones = Flats.of(BeingPainter.facesTheEye(plate.across(), plate.up()) ? plate.front() : plate.back(), light);
        double x = plate.middle().x() * radius;
        double y = plate.middle().screenY() * radius;
        double reach = (1 - PLATE_EDGE) * Math.min(plate.across().length(), plate.up().length()) * radius;
        g.setColor(tones.light());
        g.fill(outline);
        g.setColor(tones.body());
        AffineTransform inner = AffineTransform.getTranslateInstance(-LIGHT_X * reach, -LIGHT_Y * reach);
        inner.concatenate(shrunk(PLATE_EDGE, x, y));
        g.fill(inner.createTransformedShape(outline));
    }

    /** One of three tones by how far up a face looks, which no turn of the being changes, or its own where it shines. */
    static Color toneOf(BeingPart.Facet facet, BeingPoint normal, SceneLight light) {
        if (facet.finish() == BeingPart.Facet.Finish.SHINING) {
            return facet.color();
        }
        double up = normal.z() / normal.length();
        if (up > STEADY_TOP || facet.finish() == BeingPart.Facet.Finish.LIT) {
            return BeingPainter.mix(facet.color(), light.on(Tones.of(facet.color())).highlight(), LIGHT);
        }
        return up > STEADY_UNDER ? facet.color()
                : BeingPainter.mix(facet.shaded(), light.on(Tones.of(facet.shaded())).shade(), SHADE);
    }

    /** A bend in the tones of a soft mass, which begin only where it has left the mass it grows out of. */
    private static void bend(Graphics2D g, BeingPart.Bend bend, Shape outline, double radius, SceneLight light) {
        swept(g, bend.limbs(), outline, radius, Flats.of(bend.color(), light));
        if (bend.tipFrom() < bend.limbs().size()) {
            List<BeingPart.Limb> tip = bend.limbs().subList(bend.tipFrom(), bend.limbs().size());
            swept(g, tip, BeingOutlines.bendOutline(tip, radius), radius, Flats.of(bend.tip(), light));
        }
    }

    private static void swept(Graphics2D g, List<BeingPart.Limb> stretches, Shape outline, double radius, Flats tones) {
        g.setColor(tones.shade());
        g.fill(outline);
        g.setColor(tones.light());
        g.fill(BeingOutlines.bendOutline(inset(stretches, SHADE_DEEP, 0), radius));
        g.setColor(tones.body());
        g.fill(BeingOutlines.bendOutline(inset(stretches, SHADE_DEEP, LIGHT_DEEP), radius));
    }

    /** {@code stretches} thinned by a crescent {@code shade} deep away from the light and one {@code lit} deep toward it. */
    private static List<BeingPart.Limb> inset(List<BeingPart.Limb> stretches, double shade, double lit) {
        List<BeingPart.Limb> inner = new ArrayList<>(stretches.size());
        for (int i = 0; i < stretches.size(); i++) {
            BeingPart.Limb limb = stretches.get(i);
            double from = Math.min(1, i / BEND_ROOT);
            double to = Math.min(1, (i + 1) / BEND_ROOT);
            inner.add(BeingPart.Limb.soft(inset(limb.from(), limb.fromRadius() * from, shade, lit),
                    limb.fromRadius() * (1 - from * (shade + lit) / 2), inset(limb.to(), limb.toRadius() * to, shade, lit),
                    limb.toRadius() * (1 - to * (shade + lit) / 2), limb.color()));
        }
        return inner;
    }

    private static BeingPoint inset(BeingPoint at, double thick, double shade, double lit) {
        double by = thick * (shade - lit) / 2;
        return new BeingPoint(at.x() + LIGHT_X * by, at.y() + LIGHT_Y * by, at.z());
    }

    /** What a {@code being} on the ground darkens, or the veil of one that flies. */
    static void shadow(Graphics2D g, Being being, double radius, SceneLight light) {
        if (being.shadow() > 0) {
            boolean flies = being.hover() > 0;
            filled(g, shadowOf(being, radius), flies ? VEIL : light.shadowOf(255), flies ? VEIL_ALPHA : SHADOW_ALPHA);
        }
    }

    static Ellipse2D shadowOf(Being being, double radius) {
        boolean flies = being.hover() > 0;
        double wide = being.shadow() * radius;
        double x = (flies ? VEIL_X : SHADOW_X) * radius;
        double y = (flies ? VEIL_Y : SHADOW_Y) * radius;
        return new Ellipse2D.Double(x - wide, y - wide * SQUASH, wide * 2, wide * 2 * SQUASH);
    }

    private static void filled(Graphics2D g, Shape shape, Color color, double alpha) {
        Composite composite = g.getComposite();
        if (alpha < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.clamp(alpha, 0, 1)));
        }
        g.setColor(color);
        g.fill(shape);
        g.setComposite(composite);
    }

    private static Shape between(Shape outer, Shape inner) {
        Path2D.Double ring = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        ring.append(outer, false);
        ring.append(inner, false);
        return ring;
    }

    /** Everything drawn toward ({@code x}, {@code y}), {@code by} as large. */
    private static AffineTransform shrunk(double by, double x, double y) {
        return new AffineTransform(by, 0, 0, by, x - x * by, y - y * by);
    }
}
