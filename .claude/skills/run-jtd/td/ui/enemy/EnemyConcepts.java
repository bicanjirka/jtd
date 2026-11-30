package td.ui.enemy;

import td.ui.paint.SceneLight;
import td.ui.paint.Tones;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Concept art for the enemy visual revamp, lab code: six pilot beings built from a few solids, painted in the board's
 * own projection (ground true to plan, a height rising {@link #LIFT} of itself up the screen, light from the top
 * left). Units are body radii; a being faces +x and stands on its ground centre. Nothing here is game code.
 */
public final class EnemyConcepts {

    /** The share of a height that shows up the screen, as the towers have it. */
    public static final double LIFT = 0.42;
    /** Toward the light: from the west, a little north, and high, so a side facing down the screen is in half shade. */
    private static final double[] LIGHT = unit(-0.6, -0.15, 0.78);
    private static final int ROUND = 20;
    private static final double[] VIEW = unit(0, LIFT, 1);
    private static final double SHADOW_X = 0.3;
    private static final double SHADOW_Y = 0.1;
    private static final int SHADOW_ALPHA = 105;
    private static final Color HOVER_SHADOW = new Color(104, 112, 136);

    private EnemyConcepts() {
    }

    public enum Pilot {
        WALKER(EnemyLook.CIRCLE, 1.3, 6.5f, 6.5f, 6.5f, 6.5f, 6.5f),
        KNIGHT(EnemyLook.SQUARE, 1.3, 6f, 6.6f, 7.4f, 8.6f, 11f),
        HORNET(EnemyLook.HORNET, 1.2, 6.2f, 6.8f, 7.6f, 9.4f, 13f),
        GOLEM(EnemyLook.GOLEM, 1.15, 8f, 8f, 8f, 8f, 8f),
        MENDER(EnemyLook.MENDER, 1.3, 6f, 6.6f, 7.4f, 8.6f, 11f),
        WARDEN(EnemyLook.WARDEN, 1.0, 22f, 22f, 22f, 22f, 22f);

        private final EnemyLook today;
        /** How large its art is drawn against its body radius: a figure stands narrower than a token lies. */
        private final double art;
        private final float[] radii;

        Pilot(EnemyLook today, double art, float... radii) {
            this.today = today;
            this.art = art;
            this.radii = radii;
        }

        /** Its body radius in board pixels at the board's own scale, by rank from 0 (Grunt) to 4 (Boss). */
        public float radius(int rank) {
            return this.radii[rank];
        }
    }

    /** How a face takes the light: every side one shade and tops rimmed, as today, or each face by the way it faces. */
    public enum Shading { ONE_SHADE, FACETS, PAINTED }

    /** Where a being is in its stride (0 to 1, one full cycle), how far through a cast's wind-up, how far gone. */
    public record Pose(double gait, double cast, double death) {
        public static Pose still() {
            return new Pose(0, 0, 0);
        }

        public static Pose walking(double gait) {
            return new Pose(gait, 0, 0);
        }
    }

    private enum Kind { LIT, GLOW, WING }

    /** A plan polygon swept from one height to another, its top shrunk about its middle and shifted. */
    private record Solid(double[][] base, double z0, double z1, double taper, double dx, double dy, Color color,
                         Kind kind, double alpha) {
        Solid taper(double share) {
            return new Solid(this.base, this.z0, this.z1, share, this.dx, this.dy, this.color, this.kind, this.alpha);
        }

        Solid lean(double x, double y) {
            return new Solid(this.base, this.z0, this.z1, this.taper, x, y, this.color, this.kind, this.alpha);
        }

        Solid as(Kind other, double opacity) {
            return new Solid(this.base, this.z0, this.z1, this.taper, this.dx, this.dy, this.color, other, opacity);
        }

        Solid lifted(double by) {
            return new Solid(this.base, this.z0 + by, this.z1 + by, this.taper, this.dx, this.dy, this.color, this.kind, this.alpha);
        }

        double[] middle() {
            double x = 0;
            double y = 0;
            for (double[] p : this.base) {
                x += p[0];
                y += p[1];
            }
            return new double[] {x / this.base.length, y / this.base.length};
        }
    }

    /** A halo round a light: where, how wide, what colour, how strong. */
    private record Halo(double x, double y, double z, double radius, Color color, double alpha) {
    }

    private static final class Body {
        private final List<Solid> solids = new ArrayList<>();
        private final List<Halo> halos = new ArrayList<>();
        private double hover;

        Solid add(double[][] base, double z0, double z1, Color color) {
            Solid solid = new Solid(base, z0, z1, 1, 0, 0, color, Kind.LIT, 1);
            this.solids.add(solid);
            return solid;
        }

        void put(Solid solid) {
            this.solids.set(this.solids.size() - 1, solid);
        }
    }

    // ---------------------------------------------------------------- painting

    /** Today's body for {@code pilot}, painted by the game's own painter. */
    public static void paintToday(Graphics2D g, Pilot pilot, double x, double y, double facing, double radius, SceneLight light) {
        EnemySprites.paint(g, new EnemyBodyDraw(pilot.today, (float) x, (float) y, facing, (float) radius, 0f), light);
    }

    /** The proposed being, its ground centre at {@code x, y}, {@code radius} pixels to a body radius. */
    public static void paint(Graphics2D g, Pilot pilot, int rank, Pose pose, double x, double y, double facing, double bodyRadius,
            SceneLight light, Shading shading) {
        if (shading == Shading.PAINTED) {
            EnemyPainterly.paint(g, pilot, rank, pose, x, y, facing, bodyRadius, light);
            return;
        }
        double radius = bodyRadius * pilot.art;
        Body body = build(pilot, rank, pose);
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        List<Solid> turned = new ArrayList<>();
        for (Solid s : body.solids) {
            double[][] base = new double[s.base.length][];
            for (int i = 0; i < base.length; i++) {
                base[i] = new double[] {s.base[i][0] * cos - s.base[i][1] * sin, s.base[i][0] * sin + s.base[i][1] * cos};
            }
            turned.add(new Solid(base, s.z0 + body.hover, s.z1 + body.hover, s.taper, s.dx * cos - s.dy * sin,
                    s.dx * sin + s.dy * cos, s.color, s.kind, s.alpha));
        }
        float fade = (float) Math.clamp(1 - pose.death * pose.death, 0, 1);
        Composite composite = g.getComposite();
        if (fade < 1f) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));
        }
        shadow(g, body, turned, x, y, radius, light);
        turned.sort(Comparator.comparingDouble(s -> LIFT * (s.middle()[1] + s.dy / 2) + (s.z0 + s.z1) / 2));
        for (Halo halo : body.halos) {
            double hx = x + (halo.x * cos - halo.y * sin) * radius;
            double hy = y + (halo.x * sin + halo.y * cos - LIFT * (halo.z + body.hover)) * radius;
            float r = (float) (halo.radius * radius);
            g.setPaint(new RadialGradientPaint((float) hx, (float) hy, r, new float[] {0f, 1f},
                    new Color[] {alpha(halo.color, halo.alpha), alpha(halo.color, 0)}));
            g.fill(new Ellipse2D.Double(hx - r, hy - r, r * 2, r * 2));
        }
        for (Solid s : turned) {
            solid(g, s, x, y, radius, light, shading);
        }
        g.setComposite(composite);
    }

    private static void shadow(Graphics2D g, Body body, List<Solid> solids, double x, double y, double radius, SceneLight light) {
        if (body.hover > 0) {
            double half = radius * 0.62;
            g.setColor(alpha(HOVER_SHADOW, 0.36));
            g.fill(new Ellipse2D.Double(x - half, y + radius * 0.1 - half * 0.42, half * 2, half * 0.84));
            return;
        }
        Area cast = new Area();
        for (Solid s : solids) {
            if (s.kind != Kind.LIT) {
                continue;
            }
            List<double[]> points = new ArrayList<>();
            double[] mid = s.middle();
            for (double[] p : s.base) {
                points.add(new double[] {p[0] + SHADOW_X * s.z0, p[1] + SHADOW_Y * s.z0});
                points.add(new double[] {mid[0] + (p[0] - mid[0]) * s.taper + s.dx + SHADOW_X * s.z1,
                        mid[1] + (p[1] - mid[1]) * s.taper + s.dy + SHADOW_Y * s.z1});
            }
            cast.add(new Area(path(hull(points), x, y, radius)));
        }
        g.setColor(light.shadowOf(SHADOW_ALPHA));
        g.fill(cast);
    }

    private static void solid(Graphics2D g, Solid s, double x, double y, double radius, SceneLight light, Shading shading) {
        int n = s.base.length;
        double[] mid = s.middle();
        double[][] bottom = new double[n][];
        double[][] top = new double[n][];
        for (int i = 0; i < n; i++) {
            bottom[i] = new double[] {s.base[i][0], s.base[i][1], s.z0};
            top[i] = new double[] {mid[0] + (s.base[i][0] - mid[0]) * s.taper + s.dx,
                    mid[1] + (s.base[i][1] - mid[1]) * s.taper + s.dy, s.z1};
        }
        double winding = Math.signum(area(s.base));
        Tones tones = light.on(Tones.of(s.color));
        Composite composite = g.getComposite();
        if (s.alpha < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) s.alpha));
        }
        g.setStroke(new BasicStroke(0.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        record Face(double[][] points, double[] normal, double depth) {
        }
        List<Face> faces = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double[] edge = {bottom[j][0] - bottom[i][0], bottom[j][1] - bottom[i][1], 0};
            double[] rise = {top[i][0] - bottom[i][0], top[i][1] - bottom[i][1], top[i][2] - bottom[i][2]};
            double[] normal = cross(edge, rise);
            double[] outward = {winding * edge[1], -winding * edge[0]};
            if (normal[0] * outward[0] + normal[1] * outward[1] < 0 || (Math.hypot(normal[0], normal[1]) < 1e-9 && normal[2] < 0)) {
                normal = new double[] {-normal[0], -normal[1], -normal[2]};
            }
            double length = Math.sqrt(dot(normal, normal));
            if (length < 1e-9) {
                continue;
            }
            normal = new double[] {normal[0] / length, normal[1] / length, normal[2] / length};
            double[][] points = s.taper < 0.02 ? new double[][] {bottom[i], bottom[j], top[i]}
                    : new double[][] {bottom[i], bottom[j], top[j], top[i]};
            faces.add(new Face(points, normal, LIFT * (bottom[i][1] + bottom[j][1]) / 2));
        }
        faces.sort(Comparator.comparingDouble(Face::depth));
        if (s.taper >= 0.02) {
            faces.add(new Face(top, new double[] {0, 0, 1}, 0));
        }
        for (Face face : faces) {
            if (dot(face.normal, VIEW) <= 1e-6) {
                continue;
            }
            Path2D shape = path3(Arrays.asList(face.points), x, y, radius);
            boolean isTop = face.normal[2] > 0.999;
            Color color = switch (s.kind) {
                case GLOW, WING -> s.color;
                case LIT -> shading != Shading.ONE_SHADE ? facet(tones, face.normal)
                        : face.normal[2] >= 0.5 ? tones.body() : tones.shade();
            };
            if (s.kind == Kind.LIT && shading == Shading.ONE_SHADE && isTop) {
                // Today's top: lit along its top-left rim, its own colour within.
                double rim = Math.max(1, radius * 0.09);
                g.setColor(tones.highlight());
                g.fill(shape);
                g.draw(shape);
                java.awt.Shape clip = g.getClip();
                g.clip(shape);
                g.setColor(tones.body());
                g.fill(java.awt.geom.AffineTransform.getTranslateInstance(rim, rim).createTransformedShape(shape));
                g.setClip(clip);
            } else {
                g.setColor(color);
                g.fill(shape);
                g.draw(shape);
            }
        }
        g.setComposite(composite);
    }

    /**
     * A face's tone by how it faces the light, in a few flat bands: a level top is the body's own colour exactly, a
     * face turned to the light is rimmed, and the rest fall into light, half and full shade.
     */
    private static Color facet(Tones tones, double[] normal) {
        if (normal[2] > 0.999) {
            return tones.body();
        }
        double level = LIGHT[2];
        double lit = dot(normal, LIGHT);
        if (lit >= level + 0.08) {
            return mix(tones.body(), tones.highlight(), 0.6);
        }
        double share = (level - lit) / 2.0;
        return mix(tones.body(), tones.shade(), share < 0.25 ? 0.1 : share < 0.55 ? 0.42 : 0.72);
    }

    // ---------------------------------------------------------------- the pilots

    private static Body build(Pilot pilot, int rank, Pose pose) {
        return switch (pilot) {
            case WALKER -> walker(pose);
            case KNIGHT -> knight(rank, pose);
            case HORNET -> hornet(pose);
            case GOLEM -> golem(pose);
            case MENDER -> mender(pose);
            case WARDEN -> warden(pose);
        };
    }

    /** A footman under a round travelling cloak: a standing figure, round as the Walker has always been. */
    private static Body walker(Pose pose) {
        Body b = new Body();
        double step = Math.sin(2 * Math.PI * pose.gait);
        double bob = 0.08 * Math.abs(step);
        Color cloak = new Color(72, 200, 212);
        Color hood = new Color(190, 240, 240);
        Color pack = new Color(44, 128, 142);
        Color boot = new Color(34, 84, 96);
        b.add(at(box(0.24, 0.17), 0.52 + 0.4 * step, 0.32), 0, 0.2, boot);
        b.add(at(box(0.24, 0.17), 0.52 - 0.4 * step, -0.32), 0, 0.2, boot);
        b.put(b.add(ngon(ROUND, 0.82, 9), 0.1 + bob, 1.5 + bob, cloak).taper(0.5));
        b.put(b.add(at(box(0.22, 0.3), -0.52, 0), 0.7 + bob, 1.4 + bob, pack).taper(0.85));
        b.put(b.add(at(ngon(ROUND, 0.4, 9), 0.1, 0), 1.5 + bob, 2.05 + bob, hood).taper(0.8));
        return b;
    }

    /** A man-at-arms behind a leaning pavise: the plate is the square the Knight has always been. */
    private static Body knight(int rank, Pose pose) {
        Body b = new Body();
        double step = Math.sin(2 * Math.PI * pose.gait);
        double bob = 0.06 * Math.abs(step);
        Color plate = new Color(232, 165, 170);
        Color cloth = new Color(165, 95, 105);
        Color steel = new Color(244, 230, 228);
        Color boot = new Color(84, 50, 58);
        Color crest = new Color(196, 64, 78);
        Color trim = rank >= 4 ? new Color(240, 200, 90) : steel;
        double lean = -0.3;
        double shieldFoot = 0.1;
        double shieldTop = 1.5;
        b.add(at(box(0.24, 0.17), 0.12 + 0.36 * step, 0.32), 0, 0.2, boot);
        b.add(at(box(0.24, 0.17), 0.12 - 0.36 * step, -0.32), 0, 0.2, boot);
        b.put(b.add(at(box(0.36, rank >= 3 ? 0.66 : 0.54), -0.3, 0), 0.1 + bob, 1.4 + bob, cloth).taper(0.8));
        b.put(b.add(at(box(0.06, 0.74), 0.84, 0), shieldFoot + bob, shieldTop + bob, plate).lean(lean, 0));
        if (rank >= 2) {
            double band = 0.26;
            b.put(b.add(at(box(0.06, 0.74), 0.84 + lean, 0), shieldTop + bob, shieldTop + band + bob, trim)
                    .lean(lean * band / (shieldTop - shieldFoot), 0));
        }
        b.put(b.add(at(ngon(6, 0.36, 0), -0.3, 0), 1.4 + bob, 1.95 + bob, steel).taper(0.6));
        if (rank >= 3) {
            b.add(at(box(0.3, 0.07), -0.3, 0), 1.95 + bob, 2.28 + bob, crest);
        }
        if (rank >= 4) {
            b.add(at(box(0.05, 0.05), -0.8, 0), 0.1, 3.1, boot);
            b.put(b.add(at(box(0.3, 0.04), -1.14, 0), 2.45, 3.1, crest).lean(0, 0.2));
        }
        return b;
    }

    /** Three masses in a row over its shadow, wings that open and close as it flies. */
    private static Body hornet(Pose pose) {
        Body b = new Body();
        b.hover = 0.6 + 0.07 * Math.sin(2 * Math.PI * pose.gait);
        double beat = 0.5 + 0.5 * Math.cos(4 * Math.PI * pose.gait);
        Color shell = new Color(226, 122, 58);
        Color head = new Color(246, 176, 76);
        Color dark = new Color(58, 38, 26);
        Color wing = new Color(255, 240, 210);
        b.put(b.add(new double[][] {{-0.86, -0.18}, {-0.86, 0.18}, {-1.36, 0}}, 0.08, 0.34, dark).taper(0.3));
        b.put(b.add(at(ell(12, 0.6, 0.4), -0.44, 0), 0, 0.5, shell).taper(0.5).lean(-0.14, 0));
        b.put(b.add(at(ell(12, 0.13, 0.41), -0.5, 0), 0.02, 0.5, dark).taper(0.6).lean(-0.06, 0));
        b.put(b.add(at(ngon(12, 0.36, 15), 0.24, 0), 0, 0.56, dark).taper(0.7));
        b.put(b.add(at(ngon(12, 0.26, 15), 0.74, 0), 0.04, 0.46, head).taper(0.6));
        double spread = 0.55 + 0.45 * beat;
        for (int side = -1; side <= 1; side += 2) {
            double[][] kite = {{0.34, 0.1 * side}, {0.1, 1.0 * side * spread}, {-0.58, 1.06 * side * spread}, {-0.36, 0.18 * side}};
            b.put(b.add(kite, 0.58, 0.61, wing).as(Kind.WING, 0.55 + 0.25 * beat));
        }
        return b;
    }

    /** Stacked boulders: the hexagon is its trunk, its fists swing against its feet, and it comes apart stone by stone. */
    private static Body golem(Pose pose) {
        Body b = new Body();
        double step = Math.sin(2 * Math.PI * pose.gait);
        double gone = pose.death;
        Color stone = new Color(150, 140, 125);
        Color dark = new Color(98, 90, 80);
        Color pale = new Color(192, 184, 168);
        double drop = 1 - 0.75 * gone;
        scatter(b, at(box(0.34, 0.26), 0.12 + 0.2 * step, 0.46), 0, 0.36, dark, 1, gone, drop);
        scatter(b, at(box(0.34, 0.26), 0.12 - 0.2 * step, -0.46), 0, 0.36, dark, 1, gone, drop);
        if (gone == 0) {
            b.put(b.add(ngon(6, 0.8, 0), 0.36, 1.5, stone).taper(0.8));
        } else {
            double[][] hex = ngon(6, 0.8, 0);
            for (int i = 0; i < 3; i++) {
                double[][] chunk = {{0, 0}, hex[2 * i], hex[2 * i + 1], hex[(2 * i + 2) % 6]};
                scatter(b, chunk, 0.36, 1.5, stone, 0.85, gone, drop);
            }
        }
        scatter(b, at(ngon(5, 0.32, 0), 0.3 - 0.26 * step, 0.98), 0.3, 0.86, dark, 0.8, gone, drop);
        scatter(b, at(ngon(5, 0.32, 0), 0.3 + 0.26 * step, -0.98), 0.3, 0.86, dark, 0.8, gone, drop);
        scatter(b, at(ngon(5, 0.36, 36), 0.2, 0), 1.5, 1.96, pale, 0.7, gone, drop);
        return b;
    }

    /** A stone of a body coming apart: it slides away from the middle and settles to the ground. */
    private static void scatter(Body b, double[][] base, double z0, double z1, Color color, double taper, double gone, double drop) {
        double x = 0;
        double y = 0;
        for (double[] p : base) {
            x += p[0] / base.length;
            y += p[1] / base.length;
        }
        double far = Math.hypot(x, y);
        double away = far < 0.05 ? 0 : 0.7 * gone / far;
        double low = z0 * (1 - gone);
        b.put(b.add(at(base, x * away + (far < 0.3 ? 0.35 * gone : 0), y * away), low, low + (z1 - z0) * drop, color).taper(taper));
    }

    /** A robed healer: the green cross is the light on its staff, and flares while it winds up a cast. */
    private static Body mender(Pose pose) {
        Body b = new Body();
        double bob = 0.06 * Math.abs(Math.sin(2 * Math.PI * pose.gait));
        double cast = pose.cast;
        Color robe = new Color(120, 220, 150);
        Color hood = new Color(210, 247, 222);
        Color wood = new Color(52, 112, 78);
        Color lamp = new Color(238, 255, 242);
        b.put(b.add(ngon(ROUND, 0.72, 9), 0.06 + bob, 1.6 + bob, robe).taper(0.42));
        b.put(b.add(at(ngon(ROUND, 0.33, 9), 0.06, 0), 1.6 + bob, 2.1 + bob, hood).taper(0.8));
        b.add(at(box(0.05, 0.05), 0.42, 0.62), 0, 2.5, wood);
        double arm = 0.32 * (1 + 0.5 * cast);
        double top = 2.58 + 0.3 * cast;
        b.put(b.add(at(box(arm, 0.1), 0.42, 0.62), top, top + 0.07, lamp).as(Kind.GLOW, 1));
        b.put(b.add(at(box(0.1, arm), 0.42, 0.62), top, top + 0.07, lamp).as(Kind.GLOW, 1));
        b.halos.add(new Halo(0.42, 0.62, top, 0.55 + 0.9 * cast, robe, 0.4 + 0.3 * cast));
        return b;
    }

    /** The brood's queen: a long segmented body on six legs, the spiked crest worn as a collar round its gold gem. */
    private static Body warden(Pose pose) {
        Body b = new Body();
        double step = Math.sin(2 * Math.PI * pose.gait);
        Color red = new Color(173, 60, 52);
        Color deep = new Color(126, 42, 44);
        Color lite = new Color(208, 96, 80);
        Color gold = new Color(240, 190, 60);
        Color leg = new Color(74, 30, 34);
        for (int i = 0; i < 3; i++) {
            double swing = 0.1 * step * (i % 2 == 0 ? 1 : -1);
            b.add(at(box(0.08, 0.2), 0.5 - 0.3 * i + swing, 0.62), 0, 0.14, leg);
            b.add(at(box(0.08, 0.2), 0.5 - 0.3 * i - swing, -0.62), 0, 0.14, leg);
        }
        b.put(b.add(at(ell(12, 0.24, 0.27), -0.88, 0), 0, 0.42, red).taper(0.55));
        b.put(b.add(at(ell(12, 0.32, 0.43), -0.55, 0), 0, 0.62, deep).taper(0.7));
        b.put(b.add(at(ell(12, 0.36, 0.52), -0.14, 0), 0, 0.76, red).taper(0.7));
        b.put(b.add(at(ngon(6, 0.22, 0), 0.84, 0), 0, 0.5, deep).taper(0.65));
        b.put(b.add(at(ngon(12, 0.36, 15), 0.34, 0), 0, 0.84, deep).taper(0.85));
        b.add(at(star(8, 0.62, 0.36), 0.34, 0), 0.84, 0.98, lite);
        b.put(b.add(at(ngon(6, 0.17, 0), 0.34, 0), 0.98, 1.36, gold).taper(0.4));
        b.halos.add(new Halo(0.34, 0, 1.2, 0.5, gold, 0.3));
        return b;
    }

    // ---------------------------------------------------------------- geometry

    private static double[][] ngon(int sides, double radius, double turnDegrees) {
        return ell(sides, radius, radius, Math.toRadians(turnDegrees));
    }

    private static double[][] ell(int sides, double rx, double ry) {
        return ell(sides, rx, ry, Math.PI / sides);
    }

    private static double[][] ell(int sides, double rx, double ry, double turn) {
        double[][] points = new double[sides][];
        for (int i = 0; i < sides; i++) {
            double a = turn + 2 * Math.PI * i / sides;
            points[i] = new double[] {rx * Math.cos(a), ry * Math.sin(a)};
        }
        return points;
    }

    private static double[][] star(int tips, double outer, double inner) {
        double[][] points = new double[tips * 2][];
        for (int i = 0; i < tips * 2; i++) {
            double a = Math.PI * i / tips;
            double r = i % 2 == 0 ? outer : inner;
            points[i] = new double[] {r * Math.cos(a), r * Math.sin(a)};
        }
        return points;
    }

    private static double[][] box(double halfX, double halfY) {
        return new double[][] {{-halfX, -halfY}, {halfX, -halfY}, {halfX, halfY}, {-halfX, halfY}};
    }

    private static double[][] at(double[][] points, double x, double y) {
        double[][] moved = new double[points.length][];
        for (int i = 0; i < points.length; i++) {
            moved[i] = new double[] {points[i][0] + x, points[i][1] + y};
        }
        return moved;
    }

    private static double area(double[][] points) {
        double sum = 0;
        for (int i = 0; i < points.length; i++) {
            double[] a = points[i];
            double[] c = points[(i + 1) % points.length];
            sum += a[0] * c[1] - c[0] * a[1];
        }
        return sum / 2;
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

    private static Path2D path(List<double[]> ground, double x, double y, double radius) {
        Path2D path = new Path2D.Double();
        for (int i = 0; i < ground.size(); i++) {
            double px = x + ground.get(i)[0] * radius;
            double py = y + ground.get(i)[1] * radius;
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.closePath();
        return path;
    }

    private static Path2D path3(List<double[]> points, double x, double y, double radius) {
        Path2D path = new Path2D.Double();
        for (int i = 0; i < points.size(); i++) {
            double[] p = points.get(i);
            double px = x + p[0] * radius;
            double py = y + (p[1] - LIFT * p[2]) * radius;
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.closePath();
        return path;
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] unit(double x, double y, double z) {
        double length = Math.sqrt(x * x + y * y + z * z);
        return new double[] {x / length, y / length, z / length};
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
