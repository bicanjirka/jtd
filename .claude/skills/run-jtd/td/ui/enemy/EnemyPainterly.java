package td.ui.enemy;

import td.ui.enemy.EnemyConcepts.Pilot;
import td.ui.enemy.EnemyConcepts.Pose;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * The second concept of the enemy visual revamp, lab code: the same six pilots as soft, round little beings with
 * faces, painted rather than built. A being is a handful of balls, limbs (a ball swept between two places, changing
 * size) and thin ovals in the board's own projection; each is filled in its colour, lit softly from the top left,
 * shaded toward the bottom right in the level's shadow colour, and brushed with a few dabs. Units are body radii; a
 * being faces +x and stands on its ground centre.
 */
final class EnemyPainterly {

    private static final double LIFT = EnemyConcepts.LIFT;
    private static final double VIEW_LENGTH = Math.hypot(LIFT, 1);
    private static final int ROUND = 28;

    private EnemyPainterly() {
    }

    private enum Mat { SOFT, STONE, LAMP }

    /** A pair of eyes: how big, how far apart and how high on the head they sit, and whether they shine. */
    private record Eyes(double size, double spread, double lift, Color color, boolean glowing) {
    }

    /** What a head shows where it faces: a patch (a hood's opening, a visor), and eyes. */
    private record Face(Color patch, double size, Eyes eyes) {
    }

    private sealed interface Form permits Ball, Limb, Oval {
    }

    private record Ball(double x, double y, double z, double r, Color color, Mat mat, Face face) implements Form {
    }

    private record Limb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color color,
                        Mat mat) implements Form {
    }

    /** A thin plate: a middle and two half-axes in space; {@code square} below one squares its corners. */
    private record Oval(double x, double y, double z, double[] a, double[] b, double square, Color front, Color back,
                        double alpha) implements Form {
    }

    private record Halo(double x, double y, double z, double radius, Color color, double alpha) {
    }

    private static final class Being {
        private final List<Form> forms = new ArrayList<>();
        private final List<Halo> halos = new ArrayList<>();
        private double hover;
        private double foot = 0.8;

        void ball(double x, double y, double z, double r, Color color) {
            this.forms.add(new Ball(x, y, z, r, color, Mat.SOFT, null));
        }

        void stone(double x, double y, double z, double r, Color color) {
            this.forms.add(new Ball(x, y, z, r, color, Mat.STONE, null));
        }

        void lamp(double x, double y, double z, double r, Color color) {
            this.forms.add(new Ball(x, y, z, r, color, Mat.LAMP, null));
        }

        void head(double x, double y, double z, double r, Color color, Mat mat, Face face) {
            this.forms.add(new Ball(x, y, z, r, color, mat, face));
        }

        void limb(double x0, double y0, double z0, double r0, double x1, double y1, double z1, double r1, Color color) {
            this.forms.add(new Limb(x0, y0, z0, r0, x1, y1, z1, r1, color, Mat.SOFT));
        }

        void beam(double x0, double y0, double z0, double x1, double y1, double z1, double r, Color color) {
            this.forms.add(new Limb(x0, y0, z0, r, x1, y1, z1, r, color, Mat.LAMP));
        }

        void oval(double x, double y, double z, double[] a, double[] b, double square, Color front, Color back, double alpha) {
            this.forms.add(new Oval(x, y, z, a, b, square, front, back, alpha));
        }
    }

    /** How large a pilot's art is drawn against its body radius. */
    private static double art(Pilot pilot) {
        return switch (pilot) {
            case WALKER, KNIGHT, MENDER -> 1.45;
            case HORNET -> 1.3;
            case GOLEM -> 1.2;
            case WARDEN -> 1.05;
        };
    }

    // ---------------------------------------------------------------- painting

    static void paint(Graphics2D g, Pilot pilot, int rank, Pose pose, double x, double y, double facing, double bodyRadius,
            SceneLight light) {
        double radius = bodyRadius * art(pilot);
        Being being = build(pilot, rank, pose);
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        float fade = (float) Math.clamp(1 - pose.death() * pose.death(), 0, 1);
        Composite composite = g.getComposite();
        if (fade < 1f) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));
        }
        shadow(g, being, x, y, radius, light);

        record Placed(Form form, long seed, double key) {
        }
        List<Placed> placed = new ArrayList<>();
        for (int i = 0; i < being.forms.size(); i++) {
            Form form = turned(being.forms.get(i), cos, sin, being.hover);
            placed.add(new Placed(form, 7919L * (i + 1) + 104729L * pilot.ordinal(), depth(form)));
        }
        placed.sort(Comparator.comparingDouble(Placed::key));
        for (Placed p : placed) {
            switch (p.form) {
                case Ball ball -> ball(g, ball, x, y, radius, facing, p.seed, light);
                case Limb limb -> limb(g, limb, x, y, radius, p.seed, light);
                case Oval oval -> oval(g, oval, x, y, radius, p.seed, light);
            }
        }
        for (Halo halo : being.halos) {
            double hx = x + (halo.x * cos - halo.y * sin) * radius;
            double hy = y + (halo.x * sin + halo.y * cos - LIFT * (halo.z + being.hover)) * radius;
            glow(g, hx, hy, halo.radius * radius, halo.color, halo.alpha);
        }
        g.setComposite(composite);
    }

    private static Form turned(Form form, double cos, double sin, double hover) {
        return switch (form) {
            case Ball b -> new Ball(b.x * cos - b.y * sin, b.x * sin + b.y * cos, b.z + hover, b.r, b.color, b.mat, b.face);
            case Limb l -> new Limb(l.x0 * cos - l.y0 * sin, l.x0 * sin + l.y0 * cos, l.z0 + hover, l.r0,
                    l.x1 * cos - l.y1 * sin, l.x1 * sin + l.y1 * cos, l.z1 + hover, l.r1, l.color, l.mat);
            case Oval o -> new Oval(o.x * cos - o.y * sin, o.x * sin + o.y * cos, o.z + hover,
                    new double[] {o.a[0] * cos - o.a[1] * sin, o.a[0] * sin + o.a[1] * cos, o.a[2]},
                    new double[] {o.b[0] * cos - o.b[1] * sin, o.b[0] * sin + o.b[1] * cos, o.b[2]}, o.square, o.front, o.back,
                    o.alpha);
        };
    }

    /** Nearer the eye is later: further down the board, or higher. */
    private static double depth(Form form) {
        return switch (form) {
            case Ball b -> b.y + b.z;
            case Limb l -> (l.r0 * (l.y0 + l.z0) + l.r1 * (l.y1 + l.z1)) / (l.r0 + l.r1);
            case Oval o -> o.y + o.z;
        };
    }

    private static void shadow(Graphics2D g, Being being, double x, double y, double radius, SceneLight light) {
        double wide = being.foot * radius * 1.25;
        double alpha = being.hover > 0 ? 0.32 : 0.6;
        AffineTransform before = g.getTransform();
        g.translate(x + radius * 0.14, y + radius * 0.08);
        g.scale(1, 0.55);
        Color dark = light.shadowOf(255);
        g.setPaint(new RadialGradientPaint(0f, 0f, (float) wide, new float[] {0f, 0.55f, 1f},
                new Color[] {alpha(dark, alpha), alpha(dark, alpha * 0.6), alpha(dark, 0)}));
        g.fill(new Ellipse2D.Double(-wide, -wide, wide * 2, wide * 2));
        g.setTransform(before);
    }

    private static void ball(Graphics2D g, Ball ball, double x, double y, double radius, double facing, long seed, SceneLight light) {
        double cx = x + ball.x * radius;
        double cy = y + (ball.y - LIFT * ball.z) * radius;
        double r = ball.r * radius;
        Random random = new Random(seed);
        double wobble = switch (ball.mat) {
            case SOFT -> 0.025;
            case STONE -> 0.075;
            case LAMP -> 0;
        };
        double turn = ball.mat == Mat.STONE ? facing : 0;
        double p1 = random.nextDouble() * 6.28;
        double p2 = random.nextDouble() * 6.28;
        double p3 = random.nextDouble() * 6.28;
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < ROUND; i++) {
            double a = 2 * Math.PI * i / ROUND;
            double lumpy = Math.sin(2 * (a - turn) + p1) + 0.7 * Math.sin(3 * (a - turn) + p2)
                    + (ball.mat == Mat.STONE ? 0.8 * Math.sin(5 * (a - turn) + p3) : 0);
            double rr = r * (1 + wobble * lumpy);
            points.add(new double[] {cx + rr * Math.cos(a), cy + rr * Math.sin(a)});
        }
        Shape shape = smooth(points);
        form(g, shape, cx, cy, r, ball.color, ball.mat, seed, light);
        if (ball.face != null) {
            face(g, ball, shape, cx, cy, r, facing);
        }
    }

    private static void face(Graphics2D g, Ball ball, Shape head, double cx, double cy, double r, double facing) {
        Face face = ball.face;
        double[] toward = direction(facing, 0.1);
        Shape clip = g.getClip();
        g.clip(head);
        if (face.patch != null && seen(toward) > -0.22) {
            double px = cx + toward[0] * r * 0.5;
            double py = cy + (toward[1] - LIFT * toward[2]) * r * 0.5;
            double pr = r * face.size;
            Ellipse2D patch = new Ellipse2D.Double(px - pr, py - pr, pr * 2, pr * 2);
            g.setColor(face.patch);
            g.fill(patch);
            // The hood's own shadow across the top of its opening.
            Area brow = new Area(patch);
            brow.subtract(new Area(new Ellipse2D.Double(px - pr + pr * 0.22, py - pr + pr * 0.3, pr * 2, pr * 2)));
            g.setColor(new Color(0, 0, 0, 80));
            g.fill(brow);
        }
        Eyes eyes = face.eyes;
        for (int side = -1; side <= 1 && eyes != null; side += 2) {
            double[] at = direction(facing + side * eyes.spread, eyes.lift);
            double seen = seen(at);
            if (seen < 0.15) {
                continue;
            }
            double ex = cx + at[0] * r * 0.96;
            double ey = cy + (at[1] - LIFT * at[2]) * r * 0.96;
            double wide = eyes.size * r / ball.r;
            double tall = wide * Math.clamp(0.5 + seen, 0.5, 1.05);
            if (eyes.glowing) {
                glow(g, ex, ey, wide * 2.4, eyes.color, 0.4);
            }
            g.setColor(eyes.color);
            g.fill(new Ellipse2D.Double(ex - wide, ey - tall, wide * 2, tall * 2));
            if (!eyes.glowing) {
                double glint = wide * 0.4;
                g.setColor(new Color(255, 255, 255, 235));
                g.fill(new Ellipse2D.Double(ex - wide * 0.45 - glint / 2, ey - tall * 0.5 - glint / 2, glint * 1.3, glint * 1.3));
            }
        }
        g.setClip(clip);
    }

    private static void limb(Graphics2D g, Limb limb, double x, double y, double radius, long seed, SceneLight light) {
        double ax = x + limb.x0 * radius;
        double ay = y + (limb.y0 - LIFT * limb.z0) * radius;
        double bx = x + limb.x1 * radius;
        double by = y + (limb.y1 - LIFT * limb.z1) * radius;
        double ar = limb.r0 * radius;
        double br = limb.r1 * radius;
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < ROUND; i++) {
            double a = 2 * Math.PI * i / ROUND;
            points.add(new double[] {ax + ar * Math.cos(a), ay + ar * Math.sin(a)});
            points.add(new double[] {bx + br * Math.cos(a), by + br * Math.sin(a)});
        }
        double weight = ar + br;
        double cx = (ax * ar + bx * br) / weight;
        double cy = (ay * ar + by * br) / weight;
        double r = Math.max(Math.max(ar, br), Math.hypot(bx - ax, by - ay) / 2 + Math.min(ar, br));
        form(g, smooth(hull(points)), cx, cy, r, limb.color, limb.mat, seed, light);
    }

    private static void oval(Graphics2D g, Oval oval, double x, double y, double radius, long seed, SceneLight light) {
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < ROUND; i++) {
            double a = 2 * Math.PI * i / ROUND;
            double c = Math.signum(Math.cos(a)) * Math.pow(Math.abs(Math.cos(a)), oval.square);
            double s = Math.signum(Math.sin(a)) * Math.pow(Math.abs(Math.sin(a)), oval.square);
            double px = oval.x + oval.a[0] * c + oval.b[0] * s;
            double py = oval.y + oval.a[1] * c + oval.b[1] * s;
            double pz = oval.z + oval.a[2] * c + oval.b[2] * s;
            points.add(new double[] {x + px * radius, y + (py - LIFT * pz) * radius});
        }
        double[] normal = {oval.a[1] * oval.b[2] - oval.a[2] * oval.b[1], oval.a[2] * oval.b[0] - oval.a[0] * oval.b[2],
            oval.a[0] * oval.b[1] - oval.a[1] * oval.b[0]};
        boolean front = normal[1] * LIFT + normal[2] >= 0;
        Shape shape = smooth(points);
        double cx = x + oval.x * radius;
        double cy = y + (oval.y - LIFT * oval.z) * radius;
        double r = Math.max(Math.sqrt(oval.a[0] * oval.a[0] + oval.a[1] * oval.a[1] + oval.a[2] * oval.a[2]),
                Math.sqrt(oval.b[0] * oval.b[0] + oval.b[1] * oval.b[1] + oval.b[2] * oval.b[2])) * radius;
        Composite composite = g.getComposite();
        if (oval.alpha < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) oval.alpha));
            g.setColor(oval.front);
            g.fill(shape);
            g.setColor(new Color(255, 255, 255, 150));
            g.setStroke(new BasicStroke((float) Math.max(0.6, r * 0.08), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(shape);
        } else {
            form(g, shape, cx, cy, r, front ? oval.front : oval.back, Mat.SOFT, seed, light);
        }
        g.setComposite(composite);
    }

    /**
     * Paints one form as gouache: its colour, two planes of shade toward the bottom right, two of light toward the top
     * left, a few brush dabs that follow its roundness, and a lit and a shaded edge. No gradient: every plane is flat.
     */
    private static void form(Graphics2D g, Shape shape, double cx, double cy, double r, Color color, Mat mat, long seed,
            SceneLight light) {
        if (mat == Mat.LAMP) {
            g.setColor(color);
            g.fill(shape);
            return;
        }
        Tones tones = light.on(Tones.of(color));
        Color lit = mix(color, tones.highlight(), 0.8);
        Color shade = tones.shade();
        Random random = new Random(seed * 31 + 17);
        Shape clip = g.getClip();
        g.setColor(color);
        g.fill(shape);
        g.clip(shape);

        Area half = new Area(shape);
        half.subtract(new Area(blob(cx - r * 0.2, cy - r * 0.27, r * 1.0, r * 1.0, random, 0.05)));
        g.setColor(alpha(shade, 0.5));
        g.fill(half);
        Area deep = new Area(shape);
        deep.subtract(new Area(blob(cx - r * 0.42, cy - r * 0.54, r * 1.27, r * 1.27, random, 0.05)));
        g.setColor(alpha(shade, 0.42));
        g.fill(deep);
        g.setColor(alpha(lit, 0.42));
        g.fill(blob(cx - r * 0.3, cy - r * 0.38, r * 0.54, r * 0.45, random, 0.09));
        g.setColor(alpha(lit, 0.5));
        g.fill(blob(cx - r * 0.4, cy - r * 0.48, r * 0.26, r * 0.2, random, 0.12));

        int dabs = mat == Mat.STONE ? 7 : 5;
        for (int i = 0; i < dabs; i++) {
            double from = random.nextDouble() * 360;
            double sweep = 26 + random.nextDouble() * 44;
            double ring = r * (0.3 + random.nextDouble() * 0.6);
            double middle = Math.toRadians(from + sweep / 2);
            // An arc's angle runs anticlockwise on the screen; the light is up and to the left.
            boolean lightSide = Math.cos(middle) * -0.6 + -Math.sin(middle) * -0.75 > 0.1;
            Color dab = lightSide ? mix(lit, light.key(), 0.25) : mix(shade, light.shadow(), 0.2);
            g.setColor(alpha(dab, lightSide ? 0.34 : 0.3));
            g.setStroke(new BasicStroke((float) (r * (0.12 + random.nextDouble() * 0.1)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(cx - ring, cy - ring, ring * 2, ring * 2, from, sweep, Arc2D.OPEN));
        }

        double rim = Math.max(0.6, r * 0.11);
        Area lightEdge = new Area(shape);
        lightEdge.subtract(new Area(AffineTransform.getTranslateInstance(rim, rim).createTransformedShape(shape)));
        g.setColor(alpha(lit, 0.5));
        g.fill(lightEdge);
        Area darkEdge = new Area(shape);
        darkEdge.subtract(new Area(AffineTransform.getTranslateInstance(-rim, -rim).createTransformedShape(shape)));
        g.setColor(alpha(shade, 0.4));
        g.fill(darkEdge);
        g.setClip(clip);
    }

    /** An uneven round patch of paint. */
    private static Shape blob(double cx, double cy, double rx, double ry, Random random, double wobble) {
        double p1 = random.nextDouble() * 6.28;
        double p2 = random.nextDouble() * 6.28;
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < ROUND; i++) {
            double a = 2 * Math.PI * i / ROUND;
            double lumpy = 1 + wobble * (Math.sin(2 * a + p1) + Math.sin(3 * a + p2));
            points.add(new double[] {cx + rx * lumpy * Math.cos(a), cy + ry * lumpy * Math.sin(a)});
        }
        return smooth(points);
    }

    private static void glow(Graphics2D g, double x, double y, double radius, Color color, double strength) {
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

    // ---------------------------------------------------------------- the pilots

    private static Being build(Pilot pilot, int rank, Pose pose) {
        return switch (pilot) {
            case WALKER -> walker(pose);
            case KNIGHT -> knight(rank, pose);
            case HORNET -> hornet(pose);
            case GOLEM -> golem(pose);
            case MENDER -> mender(pose);
            case WARDEN -> warden(pose);
        };
    }

    /** A small pilgrim in a round cyan hood far too big for it: two bright eyes in the dark of the hood, a pack, quick feet. */
    private static Being walker(Pose pose) {
        Being b = new Being();
        double step = Math.sin(2 * Math.PI * pose.gait());
        double bob = 0.07 * Math.abs(step);
        double sway = 0.05 * step;
        Color hood = new Color(72, 200, 212);
        Color cloak = new Color(52, 164, 184);
        Color pack = new Color(196, 150, 96);
        Color boot = new Color(40, 78, 96);
        Color dark = new Color(22, 50, 62);
        Color eyes = new Color(255, 246, 200);
        b.ball(0.36 + 0.3 * step, 0.3, 0.16, 0.2, boot);
        b.ball(0.36 - 0.3 * step, -0.3, 0.16, 0.2, boot);
        b.limb(0, 0, 0.42, 0.66, 0.02, sway, 1.08 + bob, 0.42, cloak);
        b.ball(-0.58, 0, 0.82 + bob, 0.3, pack);
        b.limb(-0.2, sway, 1.94 + bob, 0.22, -0.62, sway * 2, 2.04 + bob * 2, 0.07, hood);
        b.head(0.08, sway, 1.52 + bob, 0.56, hood, Mat.SOFT, new Face(dark, 0.6, new Eyes(0.14, 0.5, 0.42, eyes, true)));
        b.foot = 0.78;
        return b;
    }

    /** A stout little knight peering over the square pink shield: a bucket helm, two eyes in its visor. */
    private static Being knight(int rank, Pose pose) {
        Being b = new Being();
        double step = Math.sin(2 * Math.PI * pose.gait());
        double bob = 0.06 * Math.abs(step);
        double sway = 0.04 * step;
        Color plate = new Color(232, 165, 170);
        Color inset = new Color(250, 208, 208);
        Color cloth = new Color(176, 108, 120);
        Color back = new Color(150, 92, 104);
        Color steel = new Color(244, 232, 234);
        Color boot = new Color(96, 58, 70);
        Color visor = new Color(58, 34, 46);
        Color eyes = new Color(255, 240, 220);
        Color crest = new Color(206, 70, 86);
        Color gold = new Color(240, 200, 90);
        b.ball(0.16 + 0.28 * step, 0.3, 0.16, 0.2, boot);
        b.ball(0.16 - 0.28 * step, -0.3, 0.16, 0.2, boot);
        if (rank >= 4) {
            b.limb(-0.4, 0, 1.1 + bob, 0.36, -0.86, sway, 0.36, 0.52, crest);
        }
        b.limb(-0.05, 0, 0.4, 0.52, -0.05, sway, 0.92 + bob, 0.44, cloth);
        if (rank >= 3) {
            b.ball(-0.08, 0.52, 1.06 + bob, 0.25, steel);
            b.ball(-0.08, -0.52, 1.06 + bob, 0.25, steel);
        }
        b.limb(0, sway, 1.3 + bob, 0.5, 0, sway, 1.62 + bob, 0.46, plate);
        b.head(0, sway, 1.46 + bob, 0.5, plate, Mat.SOFT, new Face(visor, 0.56, new Eyes(0.13, 0.45, 0.3, eyes, true)));
        if (rank >= 3) {
            double plume = rank >= 4 ? 1.3 : 1;
            b.limb(-0.02, sway, 2.14 + bob, 0.17 * plume, -0.5 * plume, sway * 2, 2.3 + bob * 2 + 0.1 * plume, 0.07, crest);
        }
        double lean = Math.toRadians(16);
        double half = 0.66;
        double[] across = {0, half, 0};
        double[] up = {-half * Math.sin(lean), 0, half * Math.cos(lean)};
        double sx = 0.66;
        double sz = 0.7 + bob * 0.5;
        if (rank >= 2) {
            Color rim = rank >= 4 ? gold : steel;
            b.oval(sx - 0.02, 0, sz, new double[] {0, half * 1.14, 0}, new double[] {up[0] * 1.14, 0, up[2] * 1.14}, 0.5, rim, back, 1);
        }
        b.oval(sx, 0, sz, across, up, 0.5, plate, back, 1);
        b.oval(sx + 0.03, 0, sz + 0.01, new double[] {0, half * 0.55, 0}, new double[] {up[0] * 0.55, 0, up[2] * 0.55}, 0.55, inset, back, 1);
        b.foot = 0.85;
        return b;
    }

    /** A plump hornet: one dark band round its middle, a big-eyed head, wings a blur over its shadow. */
    private static Being hornet(Pose pose) {
        Being b = new Being();
        b.hover = 0.5 + 0.08 * Math.sin(2 * Math.PI * pose.gait());
        double beat = Math.cos(4 * Math.PI * pose.gait());
        Color shell = new Color(226, 122, 58);
        Color head = new Color(246, 176, 76);
        Color dark = new Color(64, 40, 28);
        Color wing = new Color(255, 244, 220);
        Color eye = new Color(40, 24, 18);
        b.limb(-0.9, 0, 0.36, 0.11, -1.26, 0, 0.3, 0.02, dark);
        b.limb(-0.18, 0, 0.4, 0.42, -0.74, 0, 0.36, 0.27, shell);
        b.limb(-0.4, 0, 0.4, 0.4, -0.56, 0, 0.39, 0.35, dark);
        b.ball(0.14, 0, 0.44, 0.35, dark);
        b.limb(0.72, 0.14, 0.72, 0.04, 1.0, 0.3, 0.92, 0.055, dark);
        b.limb(0.72, -0.14, 0.72, 0.04, 1.0, -0.3, 0.92, 0.055, dark);
        b.head(0.56, 0, 0.46, 0.36, head, Mat.SOFT, new Face(null, 0, new Eyes(0.13, 0.62, 0.5, eye, false)));
        double tilt = Math.toRadians(18 + 30 * beat);
        for (int side = -1; side <= 1; side += 2) {
            double[] out = {-0.18, side * 0.46 * Math.cos(tilt), 0.46 * Math.sin(tilt)};
            double[] along = {0.24, side * 0.08, 0};
            b.oval(0.02 + out[0], side * 0.3 + out[1], 0.78 + out[2], out, along, 1, wing, wing, 0.6);
        }
        b.foot = 0.6;
        return b;
    }

    /** A boulder with a face: small bright eyes under a heavy brow, big fists, moss on its back, and it falls to stones. */
    private static Being golem(Pose pose) {
        Being b = new Being();
        double step = Math.sin(2 * Math.PI * pose.gait());
        double gone = pose.death();
        double rock = 0.04 * step;
        Color stone = new Color(150, 140, 125);
        Color dark = new Color(108, 99, 88);
        Color pale = new Color(186, 178, 162);
        Color crevice = new Color(52, 46, 42);
        Color eyes = new Color(255, 196, 96);
        Color moss = new Color(128, 160, 92);
        if (gone > 0) {
            double[][] stones = {{0.1, 0.45, 0.2, 0.3}, {0.1, -0.45, 0.2, 0.3}, {0.3, 0.95, 0.5, 0.34}, {0.3, -0.95, 0.5, 0.34},
                {-0.3, 0.25, 0.9, 0.5}, {-0.2, -0.35, 0.8, 0.46}, {0.35, 0.05, 0.85, 0.48}, {0.25, 0, 1.45, 0.4}};
            for (double[] s : stones) {
                double far = Math.max(0.2, Math.hypot(s[0], s[1]));
                double away = 1 + 0.75 * gone / far;
                b.stone(s[0] * away, s[1] * away, Math.max(s[3] * 0.6, s[2] * (1 - gone)), s[3] * (1 - 0.25 * gone),
                        s[3] > 0.45 ? stone : dark);
            }
            b.foot = 0.9 + 0.5 * gone;
            return b;
        }
        b.stone(0.1 + 0.2 * step, 0.45, 0.22, 0.3, dark);
        b.stone(0.1 - 0.2 * step, -0.45, 0.22, 0.3, dark);
        b.stone(0, rock, 0.95, 0.82, stone);
        b.ball(-0.3, 0.15 + rock, 1.62, 0.26, moss);
        b.stone(0.3 - 0.3 * step, 0.98, 0.52, 0.34, dark);
        b.stone(0.3 + 0.3 * step, -0.98, 0.52, 0.34, dark);
        b.head(0.26, rock, 1.42, 0.46, pale, Mat.STONE, new Face(crevice, 0.5, new Eyes(0.11, 0.42, 0.2, eyes, true)));
        b.foot = 0.95;
        return b;
    }

    /** A little healer in a green hood with a leaf's tip, carrying its green cross as a lantern that flares as it casts. */
    private static Being mender(Pose pose) {
        Being b = new Being();
        double step = Math.sin(2 * Math.PI * pose.gait());
        double cast = pose.cast();
        double bob = 0.06 * Math.abs(step) + 0.12 * cast;
        double sway = 0.04 * step;
        Color robe = new Color(96, 196, 130);
        Color hood = new Color(120, 220, 150);
        Color dark = new Color(26, 62, 46);
        Color eyes = new Color(232, 255, 236);
        Color wood = new Color(134, 100, 70);
        Color lamp = new Color(240, 255, 244);
        b.ball(0.3 + 0.24 * step, 0.26, 0.14, 0.17, dark);
        b.ball(0.3 - 0.24 * step, -0.26, 0.14, 0.17, dark);
        b.limb(0, 0, 0.42, 0.62, 0.02, sway, 1.08 + bob, 0.4, robe);
        b.limb(-0.16, sway, 1.9 + bob, 0.2, -0.5, sway * 2, 2.14 + bob, 0.05, hood);
        b.head(0.06, sway, 1.5 + bob, 0.52, hood, Mat.SOFT, new Face(dark, 0.58, new Eyes(0.13, 0.5, 0.42, eyes, true)));
        double px = 0.5;
        double py = 0.6;
        b.limb(px, py, 0.06, 0.05, px, py, 2.3, 0.05, wood);
        double arm = 0.3 * (1 + 0.5 * cast);
        double top = 2.5 + 0.3 * cast;
        b.beam(px - arm, py, top, px + arm, py, top, 0.1, lamp);
        b.beam(px, py - arm, top, px, py + arm, top, 0.1, lamp);
        b.halos.add(new Halo(px, py, top, 0.7 + 1.0 * cast, robe, 0.45 + 0.3 * cast));
        b.foot = 0.76;
        return b;
    }

    /** The brood's queen: a round crimson head under a crown of thorns and a gold gem, a plump tail, six small legs. */
    private static Being warden(Pose pose) {
        Being b = new Being();
        double step = Math.sin(2 * Math.PI * pose.gait());
        double bob = 0.03 * Math.abs(step);
        Color red = new Color(173, 60, 52);
        Color deep = new Color(140, 46, 48);
        Color lite = new Color(214, 100, 82);
        Color gold = new Color(240, 190, 60);
        Color leg = new Color(84, 34, 38);
        Color eyes = new Color(255, 226, 130);
        Color wing = new Color(255, 232, 200);
        for (int i = 0; i < 3; i++) {
            double swing = 0.1 * step * (i % 2 == 0 ? 1 : -1);
            b.ball(0.42 - 0.34 * i + swing, 0.6, 0.12, 0.12, leg);
            b.ball(0.42 - 0.34 * i - swing, -0.6, 0.12, 0.12, leg);
        }
        b.ball(-0.98, 0, 0.34, 0.24, lite);
        b.ball(-0.68, 0, 0.44, 0.38, red);
        b.ball(-0.24, 0, 0.52 + bob, 0.5, deep);
        for (int side = -1; side <= 1; side += 2) {
            b.oval(-0.3, side * 0.5, 1.0, new double[] {-0.34, side * 0.2, 0.1}, new double[] {0.1, side * 0.16, 0}, 1, wing, wing, 0.5);
        }
        double hx = 0.4;
        double hz = 0.66 + bob;
        b.head(hx, 0, hz, 0.52, red, Mat.SOFT, new Face(null, 0, new Eyes(0.085, 0.5, 0.36, eyes, true)));
        for (int i = 0; i < 8; i++) {
            double a = 2 * Math.PI * i / 8;
            b.limb(hx + 0.3 * Math.cos(a), 0.3 * Math.sin(a), hz + 0.36, 0.11, hx + 0.66 * Math.cos(a), 0.66 * Math.sin(a), hz + 0.66, 0.02,
                    lite);
        }
        b.lamp(hx, 0, hz + 0.56, 0.15, gold);
        b.halos.add(new Halo(hx, 0, hz + 0.56, 0.45, gold, 0.5));
        b.foot = 1.0;
        return b;
    }

    // ---------------------------------------------------------------- geometry

    /** A closed curve through the middles of a ring of points, rounding every corner. */
    private static Shape smooth(List<double[]> points) {
        Path2D path = new Path2D.Double();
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

    private static List<double[]> hull(List<double[]> points) {
        List<double[]> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.<double[]>comparingDouble(p -> p[0]).thenComparingDouble(p -> p[1]));
        List<double[]> out = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            int start = out.size();
            for (double[] p : sorted) {
                while (out.size() >= start + 2 && turn(out.get(out.size() - 2), out.get(out.size() - 1), p) <= 0) {
                    out.remove(out.size() - 1);
                }
                out.add(p);
            }
            out.remove(out.size() - 1);
            java.util.Collections.reverse(sorted);
        }
        return out;
    }

    private static double turn(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }

    private static Color mix(Color from, Color to, double share) {
        double t = Math.clamp(share, 0, 1);
        return new Color((int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * t),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * t),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * t));
    }

    private static Color alpha(Color color, double alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(Math.clamp(alpha, 0, 1) * 255));
    }
}
