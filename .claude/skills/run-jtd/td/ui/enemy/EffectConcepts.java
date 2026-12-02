package td.ui.enemy;

import td.ui.being.*;
import td.ui.enemy.TowerConcepts.Works;
import td.ui.paint.SceneLight;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.function.Consumer;

/**
 * Concept art for the effects revamp: the painted vocabulary every effect is built from (a puff, a flame tongue, a
 * flash, a shard, a chip, a bead) and the flat marks that lie on the ground (a scorch, a field, a hairline ring). Lab
 * code: what stands is built as {@link Works} in cell units round a ground point, {@code z} up, and painted by the
 * game's own {@link BeingPainter}; what lies is filled flat in the board's plane.
 */
final class EffectConcepts {

    static final Color WHITE = Color.WHITE;
    static final Color BLACK = Color.BLACK;

    static final Color FIRE_DEEP = new Color(0xc8401c);
    static final Color FIRE = new Color(0xf07a2a);
    static final Color FIRE_HOT = new Color(0xffb84a);
    static final Color FIRE_CORE = new Color(0xfff1c8);
    static final Color SOUL = new Color(0x5a8cff);
    static final Color SOUL_HOT = new Color(0xa8c8ff);
    static final Color SMOKE = new Color(0x5a5a62);
    static final Color DUST = new Color(0x9a8a74);
    static final Color STEAM = new Color(0xd8dce4);
    static final Color ICE = new Color(0x9fdcf2);
    static final Color TAR = new Color(0x2a2230);
    static final Color POISON = new Color(170, 210, 40);
    static final Color BLOOD = new Color(170, 30, 46);
    static final Color HAZARD = new Color(0xc8f04a);
    static final Color CHAR = new Color(0x2a2220);

    private EffectConcepts() {
    }

    static Color mix(Color a, Color b, double t) {
        return TowerConcepts.mix(a, b, t);
    }

    static Color alpha(Color c, double a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.round(255 * Math.clamp(a, 0, 1)));
    }

    /** A work with no shadow of its own: an effect's shadow, where it has one, is drawn as a ground mark. */
    static Works works() {
        return new Works().shadow(0.001);
    }

    // ------------------------------------------------------------------ what stands

    /** A painted puff: three soft masses and a paler one on top, like the Raincloud's flat planes. */
    static Works puff(Works w, double x, double y, double z, double r, Color c) {
        Color pale = mix(c, WHITE, 0.22);
        Color belly = mix(c, BLACK, 0.18);
        return w.ball(x - r * 0.42, y + r * 0.12, z + r * 0.15, r * 0.6, belly)
                .ball(x + r * 0.44, y + r * 0.08, z + r * 0.2, r * 0.56, c)
                .ball(x + r * 0.02, y - r * 0.08, z + r * 0.5, r * 0.7, c)
                .ball(x - r * 0.16, y - r * 0.12, z + r * 0.86, r * 0.42, pale);
    }

    /** One tongue of flame from {@code (x, y, z)} up {@code h}, leaning {@code lean} cells east: three tones round a core. */
    static Works tongue(Works w, double x, double y, double z, double h, double r, double lean, Color outer, Color mid,
            Color core) {
        w.flow(x, y, z + r * 0.4, r, x + lean, y, z + h, r * 0.06, outer);
        w.flow(x + lean * 0.08, y + 0.01, z + r * 0.35, r * 0.66, x + lean * 0.72, y + 0.01, z + h * 0.72, r * 0.05, mid);
        return w.flow(x + lean * 0.1, y + 0.02, z + r * 0.3, r * 0.36, x + lean * 0.42, y + 0.02, z + h * 0.42, r * 0.05,
                core);
    }

    /** A small fire: a few tongues of different heights round a hot core, and a soft halo. */
    static Works fire(Works w, double x, double y, double z, double size, double wind, double phase, Color outer, Color mid,
            Color core) {
        double[][] t = {{0, 0, 1}, {-0.38, 0.05, 0.62}, {0.36, 0.04, 0.7}, {-0.12, 0.1, 0.5}};
        for (int i = 0; i < t.length; i++) {
            double sway = 0.12 * Math.sin(phase * 5 + i * 1.7);
            double h = size * t[i][2] * (0.9 + 0.1 * Math.sin(phase * 7 + i));
            tongue(w, x + t[i][0] * size * 0.42, y + t[i][1] * size, z, h, size * 0.22 * (0.7 + 0.3 * t[i][2]),
                    (wind + sway) * h, outer, mid, core);
        }
        return w.halo(x, y, z + size * 0.35, size * 0.9, mid, 0.35);
    }

    /** A flash: a lamp-toned core and a halo of its colour. */
    static Works flash(Works w, double x, double y, double z, double r, Color c) {
        return w.lamp(x, y, z, r * 0.4, mix(c, WHITE, 0.7)).halo(x, y, z, r * 1.6, c, 0.8);
    }

    /** A bead of light: what flies home or shows a little light; a lamp and a small halo. */
    static Works bead(Works w, double x, double y, double z, double r, Color c) {
        return w.lamp(x, y, z, r, mix(c, WHITE, 0.35)).halo(x, y, z, r * 3.2, c, 0.55);
    }

    /** A chip of stone or armour: a lumpy stone mass. */
    static Works chip(Works w, double x, double y, double z, double r, Color c) {
        return w.stone(x, y, z + r * 0.6, r, c);
    }

    /** A sliver: a thin tapered mass from one point to another. */
    static Works sliver(Works w, double x0, double y0, double z0, double x1, double y1, double z1, double r, Color c) {
        return w.limb(x0, y0, z0, r, x1, y1, z1, r * 0.2, c);
    }

    /** A shard of ice or crystal, the tower lab's crystal at an effect's size. */
    static Works shard(Works w, double x, double y, double z, double h, double r, double lean, double bearing, Color c) {
        return w.shard(x, y, z, h, r, lean, bearing, c, h > 0.3 ? 2 : 1);
    }

    // ------------------------------------------------------------------ painting

    /** Paints {@code w} with its ground point at ({@code cx}, {@code cy}), a cell {@code cell} pixels. */
    static void paint(Graphics2D g, Works w, double cx, double cy, double cell, SceneLight light, long seed) {
        paint(g, w, cx, cy, cell, light, seed, 1);
    }

    static void paint(Graphics2D g, Works w, double cx, double cy, double cell, SceneLight light, long seed, double alpha) {
        if (alpha <= 0.01 || w.count() == 0) {
            return;
        }
        AffineTransform before = g.getTransform();
        Composite was = g.getComposite();
        if (alpha < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
        }
        g.translate(cx, cy);
        BeingPainter.paint(g, w.done(1), 0, cell, light, seed);
        g.setTransform(before);
        g.setComposite(was);
    }

    /** Builds a work and paints it. */
    static void paint(Graphics2D g, double cx, double cy, double cell, SceneLight light, long seed, double alpha,
            Consumer<Works> build) {
        Works w = works();
        build.accept(w);
        paint(g, w, cx, cy, cell, light, seed, alpha);
    }

    /** The screen offset of a point {@code z} cells high. */
    static double up(double z, double cell) {
        return -BeingPainter.LIFT * z * cell;
    }

    // ------------------------------------------------------------------ what lies

    /** A soft glow of {@code c}, brightest in its middle. */
    static void glow(Graphics2D g, double x, double y, double r, Color c, double a) {
        if (r <= 0.5 || a <= 0) {
            return;
        }
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[] {0f, 0.4f, 1f},
                new Color[] {alpha(c, a), alpha(c, a * 0.45), alpha(c, 0)}));
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }

    /** A hairline ring on the ground over a faint halo of its colour (the board's rule 9). */
    static void ring(Graphics2D g, double x, double y, double r, Color c, double a) {
        g.setStroke(new BasicStroke(5f));
        g.setColor(alpha(c, a * 0.14));
        g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        g.setStroke(new BasicStroke(1.1f));
        g.setColor(alpha(c, a * 0.85));
        g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }

    /** A field on the ground: fainter in its middle, stronger toward its soft edge, a hairline round it. */
    static void field(Graphics2D g, double x, double y, double r, Color c, double a) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[] {0f, 0.7f, 0.93f, 1f},
                new Color[] {alpha(c, a * 0.3), alpha(c, a * 0.55), alpha(c, a * 0.8), alpha(c, 0)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        ring(g, x, y, r * 0.96, mix(c, WHITE, 0.25), a * 0.7);
    }

    /** A scorch: a flat dark mark, darkest in its middle, soft at its edge. */
    static void scorch(Graphics2D g, double x, double y, double r, Color c, double a) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) r, new float[] {0f, 0.55f, 1f},
                new Color[] {alpha(c, a), alpha(c, a * 0.7), alpha(c, 0)}));
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }

    /** {@code shape} filled flat. */
    static void flat(Graphics2D g, Shape shape, Color c, double a) {
        g.setColor(alpha(c, a));
        g.fill(shape);
    }
}
