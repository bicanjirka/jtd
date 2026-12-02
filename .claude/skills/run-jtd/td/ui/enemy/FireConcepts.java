package td.ui.enemy;

import td.ui.being.*;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the effects revamp's fire: the Scorcher's stream as a few long tongues round a middle and a core
 * whose bands its nodes set (today's rule), every stream of one fire merged into one flame; an enemy in it burning as
 * today (a dark body ringed by a rim as hot as the fire, flame licking round its flanks, flames standing on it, embers);
 * burning ground whose flames stand and are lit like the board. Lab code.
 */
final class FireConcepts {

    /** A fire's tones: its outer flame, its middle, its white root, its smoke; and the core, the rim and the white. */
    record Tones(Color outer, Color mid, Color core, Color smoke) {
    }

    static final Tones FLAME = new Tones(new Color(0xe0521e), new Color(0xffa23a), new Color(0xfff1c8), new Color(0x4a4448));
    static final Tones DRAGON = new Tones(new Color(0xb8281a), new Color(0xff7a28), new Color(0xffe08a), new Color(0x3a2c2c));
    static final Tones SOUL = new Tones(new Color(0x4a5ae0), new Color(0x8ab0ff), new Color(0xeef4ff), new Color(0x3a3a58));

    /**
     * What a stream's nodes give it, as today: the middle tongue's and the core tongue's width (shares of the stream's
     * width) and reach (shares of its length), whether Blue Flame turns the middle white and the core blue, and how hot
     * its core burns (0 bare, 1 the hottest).
     */
    record Bands(double middleWidth, double middleReach, double coreWidth, double coreReach, boolean blue, double heat) {
        static final Bands BARE = new Bands(0.42, 0.55, 0.13, 0.32, false, 0.2);
        static final Bands CORE = new Bands(0.5, 0.78, 0.26, 0.7, false, 0.75);
        static final Bands BLUE_FLAME = new Bands(0.62, 0.82, 0.3, 0.7, true, 1);
    }

    /** One stream: from its nozzle to where it ends on the ground, its fire, how wide it fans and its bands. */
    record Jet(double sx, double sy, double ex, double ey, Tones tones, double fan, Bands bands) {
    }

    private FireConcepts() {
    }

    /** The core's tone: warm, white as it heats, light blue once strong, wholly blue under Blue Flame (today's ramp). */
    static Color core(Tones tones, Bands bands) {
        Color warm = tones == SOUL ? new Color(0xc8d6ff) : new Color(0xffe27a);
        Color blue = tones == SOUL ? new Color(0x5fd8f5) : new Color(0x62b2f5);
        return ramp(bands.blue() ? 1 : bands.heat(), warm, new Color(0xfff6d8), new Color(0xfffcf4), blue);
    }

    /** The middle's tone: the fire's own, white under Blue Flame. */
    static Color middle(Tones tones, Bands bands) {
        return bands.blue() ? (tones == SOUL ? new Color(0xf0eaff) : new Color(0xfff6e6)) : tones.mid();
    }

    /** A rim's tone at {@code heat} (0 just touched, 1 deep in a full stream, past 1 in the Core): today's ramp. */
    static Color rim(double heat, boolean soul) {
        return soul ? ramp(heat, new Color(0xa47cff), new Color(0xe0d0ff), Color.WHITE, new Color(0xa8f0ff))
                : ramp(heat, new Color(0xe04a20), new Color(0xffd040), Color.WHITE, new Color(0x9cd0ff));
    }

    static Color ramp(double heat, Color... stops) {
        double at = Math.clamp(heat, 0, 1) * (stops.length - 1);
        int i = Math.min(stops.length - 2, (int) Math.floor(at));
        return mix(stops[i], stops[i + 1], at - i);
    }

    /**
     * One tongue of the stream from ({@code x0}, {@code y0}) to ({@code x1}, {@code y1}) in screen pixels, {@code width}
     * at its widest, waving by {@code phase}: a flat tapered shape.
     */
    static Shape tongue(double x0, double y0, double x1, double y1, double width, double phase, double wave) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double len = Math.max(1e-6, Math.hypot(dx, dy));
        double nx = -dy / len;
        double ny = dx / len;
        int n = 14;
        double[][] left = new double[n + 1][];
        double[][] right = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double s = i / (double) n;
            double half = width * Math.sin(Math.PI * Math.pow(s, 0.65)) * (0.25 + 0.75 * s) * 0.5;
            double off = wave * len * 0.06 * Math.sin(phase + s * 5.5) * s;
            double cx = x0 + dx * s + nx * off;
            double cy = y0 + dy * s + ny * off;
            left[i] = new double[] {cx + nx * half, cy + ny * half};
            right[i] = new double[] {cx - nx * half, cy - ny * half};
        }
        Path2D.Double path = new Path2D.Double();
        path.moveTo(left[0][0], left[0][1]);
        for (int i = 1; i <= n; i++) {
            path.lineTo(left[i][0], left[i][1]);
        }
        for (int i = n; i >= 0; i--) {
            path.lineTo(right[i][0], right[i][1]);
        }
        path.closePath();
        return path;
    }

    /**
     * Every stream of a frame, as today in one pass: each layer of every stream of one fire goes on one path filled
     * once, so where streams cross they merge into one flame instead of doubling. Three outer tongues fanned by its
     * fan, a middle and a core tongue as wide and long as its bands, a glow on the ground under it, embers and smoke.
     */
    static void streams(Graphics2D g, List<Jet> jets, double cell, double t, SceneLight light) {
        for (Tones tones : new Tones[] {FLAME, DRAGON, SOUL}) {
            List<Jet> mine = jets.stream().filter(j -> j.tones() == tones).toList();
            if (mine.isEmpty()) {
                continue;
            }
            Path2D.Double outer = new Path2D.Double(Path2D.WIND_NON_ZERO);
            Path2D.Double mid = new Path2D.Double(Path2D.WIND_NON_ZERO);
            Path2D.Double core = new Path2D.Double(Path2D.WIND_NON_ZERO);
            Jet first = mine.get(0);
            for (Jet j : mine) {
                EffectConcepts.glow(g, (j.sx() + j.ex()) / 2 + (j.ex() - j.sx()) * 0.2, j.ey(), Math.hypot(j.ex() - j.sx(), 0) * 0.55,
                        tones.outer(), 0.22);
                double[][] fans = {{-1, 0.85, 0.9}, {1, 0.9, 1.15}, {0, 1, 0}};
                double len = Math.hypot(j.ex() - j.sx(), j.ey() - j.sy());
                double nx = -(j.ey() - j.sy()) / len;
                double ny = (j.ex() - j.sx()) / len;
                for (double[] f : fans) {
                    double tx = j.sx() + (j.ex() - j.sx()) * f[1] + nx * f[0] * j.fan() * cell * 0.7;
                    double ty = j.sy() + (j.ey() - j.sy()) * f[1] + ny * f[0] * j.fan() * cell * 0.7;
                    outer.append(tongue(j.sx(), j.sy(), tx, ty, cell * (0.42 + 0.22 * j.fan()), t * 7 + f[2] * 2, 1), false);
                }
                double width = cell * (0.42 + 0.22 * j.fan());
                Bands b = j.bands();
                mid.append(tongue(j.sx(), j.sy(), j.sx() + (j.ex() - j.sx()) * b.middleReach(),
                        j.sy() + (j.ey() - j.sy()) * b.middleReach(), width * b.middleWidth() * 1.6, t * 7 + 0.5, 0.8), false);
                core.append(tongue(j.sx(), j.sy(), j.sx() + (j.ex() - j.sx()) * b.coreReach(),
                        j.sy() + (j.ey() - j.sy()) * b.coreReach(), width * b.coreWidth() * 1.8, t * 7, 0.5), false);
            }
            g.setColor(alpha(tones.outer(), 0.7));
            g.fill(outer);
            g.setColor(alpha(middle(tones, first.bands()), first.bands().blue() ? 0.88 : 0.82));
            g.fill(mid);
            g.setColor(alpha(core(tones, first.bands()), 0.95));
            g.fill(core);
            for (Jet j : mine) {
                EffectConcepts.glow(g, j.sx(), j.sy(), cell * 0.22, core(tones, j.bands()), 0.8);
                EffectConcepts.paint(g, j.sx(), j.sy(), cell, light, 81, 1, w -> {
                    for (int i = 0; i < 4; i++) {
                        double s = (t * 0.9 + i * 0.27) % 1;
                        double x = (j.ex() - j.sx()) / cell * (0.3 + 0.7 * s);
                        double y = (j.ey() - j.sy()) / cell * (0.3 + 0.7 * s) + (i % 2 == 0 ? -0.18 : 0.12) * s;
                        EffectConcepts.bead(w, x, y, 0.1 + 0.3 * s, 0.012, tones.mid());
                    }
                });
                EffectConcepts.paint(g, j.ex(), j.ey(), cell, light, 82, 0.55, w -> {
                    EffectConcepts.puff(w, 0.15, -0.1, 0.35, 0.14, tones.smoke());
                    EffectConcepts.puff(w, 0.35, -0.15, 0.6, 0.1, mix(tones.smoke(), Color.WHITE, 0.08));
                });
            }
        }
    }

    /** One stream on its own. */
    static void stream(Graphics2D g, double sx, double sy, double ex, double ey, double cell, Tones tones, double fan,
            double t, SceneLight light) {
        streams(g, List.of(new Jet(sx, sy, ex, ey, tones, fan, Bands.BARE)), cell, t, light);
    }

    /** The walker's body as the sheets draw it, and its outline, at ({@code cx}, {@code cy}). */
    static Shape body(Graphics2D g, double cx, double cy, double cell, SceneLight light, double t) {
        Being body = EnemyBeings.of(EnemyLook.CIRCLE).drawn(BeingPose.standing(RankLook.GRUNT).withGait((t * 1.3) % 1));
        double radius = EffectConceptSheets.WALKER * cell;
        AffineTransform before = g.getTransform();
        g.translate(cx, cy);
        BeingPainter.paint(g, body, Math.PI, radius, light, 77);
        g.setTransform(before);
        return AffineTransform.getTranslateInstance(cx, cy).createTransformedShape(BeingPainter.contour(body, Math.PI, radius, 77));
    }

    /**
     * An enemy burning, painted over the fire round it, as today: heat pooling on the side the fire comes from, its body
     * darkened by {@code deep}, a rim as hot and as thick as the fire in it, tongues of flame licking round both flanks
     * and streaming off downstream, embers shed off it, and the burn's own flames standing on it. {@code fromX},
     * {@code fromY} is where the fire comes from (the nozzle; the blast's middle); {@code heat} 0..1, past it in the Core.
     */
    static void burning(Graphics2D g, Shape outline, double fromX, double fromY, double cell, SceneLight light, double heat,
            double deep, Tones tones, boolean licks, double t) {
        boolean soul = tones == SOUL;
        Rectangle2D bounds = outline.getBounds2D();
        double x = bounds.getCenterX();
        double y = bounds.getCenterY();
        double size = Math.max(bounds.getWidth(), bounds.getHeight()) / 2;
        double toward = Math.atan2(fromY - y, fromX - x);
        double down = toward + Math.PI;
        Color hot = rim(heat, soul);
        double frontX = x + Math.cos(toward) * size * 0.9;
        double frontY = y + Math.sin(toward) * size * 0.9;
        EffectConcepts.glow(g, frontX, frontY, size * 1.2, hot, 0.5 * Math.min(1, heat + 0.3));
        if (licks) {
            for (int side = -1; side <= 1; side += 2) {
                Shape lick = lick(x, y, toward, size, side, t);
                g.setPaint(new GradientPaint((float) frontX, (float) frontY, alpha(mix(tones.mid(), hot, 0.6), 0.9),
                        (float) (x + Math.cos(down) * size * 3), (float) (y + Math.sin(down) * size * 3), alpha(tones.outer(), 0)));
                g.fill(lick);
            }
        }
        g.setColor(alpha(new Color(0x1c1210), 0.2 + 0.5 * deep));
        g.fill(outline);
        g.setStroke(new BasicStroke((float) (0.07 * cell), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(hot, 0.25));
        g.draw(outline);
        g.setStroke(new BasicStroke((float) Math.max(1, 0.03 * cell * (1 + Math.min(1, heat))), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.setColor(alpha(hot, 0.9));
        g.draw(outline);
        double top = (bounds.getMinY() - y) / cell;
        EffectConcepts.paint(g, x, y, cell, light, 86, 1, w -> {
            EffectConcepts.fire(w, -size / cell * 0.35, 0.02, -top / BeingPainter.LIFT * 0.55, 0.2, licks ? -0.25 : -0.05, t,
                    tones.outer(), tones.mid(), tones.core());
            EffectConcepts.fire(w, size / cell * 0.3, 0.03, -top / BeingPainter.LIFT * 0.5, 0.15, licks ? -0.25 : -0.05, t + 2,
                    tones.outer(), tones.mid(), tones.core());
            for (int i = 0; i < 3; i++) {
                double rise = (t * 1.1 + i / 3.0) % 1;
                EffectConcepts.bead(w, (i - 1) * size / cell * 0.6 + Math.cos(down) * rise * 0.4, 0.02,
                        -top / BeingPainter.LIFT * (0.5 + 0.6 * rise), 0.01 * (1 - 0.5 * rise), mix(hot, tones.outer(), rise));
            }
        });
    }

    /** A tongue of flame splitting off the front of a body and licking round its {@code side}, streaming downstream. */
    private static Shape lick(double x, double y, double toward, double size, int side, double t) {
        double down = toward + Math.PI;
        double wobble = Math.sin(t * 11 + side * 1.9);
        double start = toward + side * 0.3;
        double flank = toward + side * (Math.PI / 2 + 0.15);
        double length = size * (2.0 + 0.35 * wobble);
        double ax = x + Math.cos(start) * size * 0.95;
        double ay = y + Math.sin(start) * size * 0.95;
        double bx = x + Math.cos(flank) * size * 1.12;
        double by = y + Math.sin(flank) * size * 1.12;
        double ex = bx + Math.cos(down + side * 0.18) * length;
        double ey = by + Math.sin(down + side * 0.18) * length;
        int n = 14;
        double[][] left = new double[n + 1][];
        double[][] right = new double[n + 1][];
        double root = size * 0.34;
        for (int i = 0; i <= n; i++) {
            double u = i / (double) n;
            double px = (1 - u) * (1 - u) * ax + 2 * (1 - u) * u * bx + u * u * ex;
            double py = (1 - u) * (1 - u) * ay + 2 * (1 - u) * u * by + u * u * ey;
            double dx = 2 * (1 - u) * (bx - ax) + 2 * u * (ex - bx);
            double dy = 2 * (1 - u) * (by - ay) + 2 * u * (ey - by);
            double len = Math.max(1e-6, Math.hypot(dx, dy));
            double nx = -dy / len;
            double ny = dx / len;
            double sway = Math.sin(t * 13 + u * 7 + side) * size * 0.12 * u;
            px += nx * sway;
            py += ny * sway;
            double w = root * Math.pow(1 - u, 0.8) * (0.55 + 0.45 * Math.sin(Math.PI * Math.min(1, u * 1.6 + 0.2)));
            left[i] = new double[] {px + nx * w, py + ny * w};
            right[i] = new double[] {px - nx * w, py - ny * w};
        }
        Path2D.Double p = new Path2D.Double();
        p.moveTo(left[0][0], left[0][1]);
        for (int i = 1; i <= n; i++) {
            p.lineTo(left[i][0], left[i][1]);
        }
        for (int i = n; i >= 0; i--) {
            p.lineTo(right[i][0], right[i][1]);
        }
        p.closePath();
        return p;
    }

    /**
     * Burning ground: one field of the fire's colour over every disc of the patch, filled once and edged only where
     * the patch ends, so overlapping grounds merge as today; flames standing on it, lit like the board; embers and a
     * smoke. {@code discs} holds each disc's centre (cells from the ground point) and radius.
     */
    static void ground(Graphics2D g, double cx, double cy, double[][] discs, double cell, SceneLight light, Tones tones, double t) {
        Path2D.Double patch = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (double[] d : discs) {
            double r = d[2] * cell;
            patch.append(new java.awt.geom.Ellipse2D.Double(cx + d[0] * cell - r, cy + d[1] * cell - r, r * 2, r * 2), false);
        }
        // a lasting state: a dark ember field in the saturation band; the flames standing on it carry the hot colour
        Color field = mix(tones.outer(), new Color(0x24120c), 0.74);
        g.setColor(alpha(field, 0.62));
        g.fill(patch);
        java.awt.geom.Area edge = new java.awt.geom.Area(patch);
        g.setStroke(new BasicStroke((float) Math.max(1, 0.06 * cell)));
        g.setColor(alpha(field, 0.25));
        g.draw(edge);
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(alpha(mix(field, tones.outer(), 0.4), 0.5));
        g.draw(edge);
        for (double[] d : discs) {
            EffectConcepts.glow(g, cx + d[0] * cell, cy + d[1] * cell, d[2] * cell * 0.7, tones.outer(), 0.1);
        }
        double[][] at = {{-0.45, -0.25, 0.4}, {0.2, -0.4, 0.3}, {0.5, 0.05, 0.36}, {-0.15, 0.3, 0.46}, {-0.6, 0.25, 0.26}};
        EffectConcepts.paint(g, cx, cy, cell, light, 83, 1, w -> {
            int k = 0;
            for (double[] d : discs) {
                for (double[] a : at) {
                    double fx = d[0] + a[0] * d[2];
                    double fy = d[1] + a[1] * d[2] * 0.8;
                    if (covered(discs, d, fx, fy)) {
                        continue;
                    }
                    EffectConcepts.fire(w, fx, fy, 0, a[2], -0.15, t + k * 1.3, tones.outer(), tones.mid(), tones.core());
                    k++;
                }
            }
        });
    }

    /** Whether a flame at ({@code x}, {@code y}) also lies on an earlier disc: it stands once, not once per disc. */
    private static boolean covered(double[][] discs, double[] own, double x, double y) {
        for (double[] d : discs) {
            if (d == own) {
                return false;
            }
            if (Math.hypot(x - d[0], y - d[1]) < d[2]) {
                return true;
            }
        }
        return false;
    }

    /** Burning ground of one disc of {@code r} cells. */
    static void ground(Graphics2D g, double cx, double cy, double r, double cell, SceneLight light, Tones tones, double t) {
        ground(g, cx, cy, new double[][] {{0, 0, r}}, cell, light, tones, t);
    }
}
