package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.BlastDraw;
import td.ui.render.EffectLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.function.Consumer;

/**
 * A Nuke going off, first force, then weight: an instant of white heat whose fire runs out over the ground and stops at
 * the blast's edge ({@link NukeGroundArt}); the fire is drawn back in, tears itself off the ground and climbs on a stem of
 * flame into a cap of large rolling puffs ({@link NukeCloudArt}), lit from inside; then it cools, darkens and drifts
 * apart, and the burnt ground goes last. All in flat tones from a deep red foot to a white-hot core.
 * <p>
 * Every part is filled anew each frame from where the blast's progress puts it ({@link NukeGrowth}), so it moves by less
 * than a pixel and cools without a step, as no kept picture could; only its glows are kept. A Nuke is rare, so it may
 * cost a few milliseconds of its frame.
 */
final class NukeBlastArt {

    private static final int RAYS = 16;
    private static final int EMBERS = 22;
    /** How far back along its way an ember's tail ends, as a share of its flight. */
    private static final double TAIL = 0.07;

    private final Graphics2D g;
    private final NukeGrowth growth;
    private final int seed;

    private NukeBlastArt(Graphics2D g, NukeGrowth growth, int seed) {
        this.g = g;
        this.growth = growth;
        this.seed = seed;
    }

    /** What a Nuke throws up: its glows and its mushroom. */
    static void paint(Graphics2D g2, BlastDraw b) {
        round(g2, b, growth -> new NukeBlastArt(g2, growth, b.seed()).standing());
    }

    /** What a Nuke lays on the ground. */
    static void ground(Graphics2D g2, BlastDraw b) {
        round(g2, b, growth -> new NukeGroundArt(g2, growth, b.seed()).lying());
    }

    /** Paints round the blast's ground point, its shapes let lie between pixels: drawn to whole ones they would jitter. */
    private static void round(Graphics2D g2, BlastDraw b, Consumer<NukeGrowth> painting) {
        AffineTransform board = g2.getTransform();
        Stroke stroke = g2.getStroke();
        Object control = g2.getRenderingHint(RenderingHints.KEY_STROKE_CONTROL);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(b.x(), b.y());
        painting.accept(NukeGrowth.of(b));
        g2.setTransform(board);
        g2.setStroke(stroke);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, control == null ? RenderingHints.VALUE_STROKE_DEFAULT : control);
    }

    /** The mushroom in flat layers, back to front. */
    private void standing() {
        NukeGrowth w = this.growth;
        NukeGroundArt ground = new NukeGroundArt(this.g, w, this.seed);
        NukeCloudArt cloud = new NukeCloudArt(this.g, w, this.seed);
        double top = -w.capHeight();
        Glows.paint(this.g, w.lean(), top, w.capWidth() * 2, color(EffectLook.NUKE_FIRE),
                0.6 * Easing.inOut(0, 0.1, w.f()) * (1 - w.cool() * 0.8) * (1 - Easing.inOut(0.6, 0.95, w.f())));
        this.rays(top);
        ground.mound();
        this.pillar();
        this.stem(cloud);
        this.heart();
        double disc = Easing.inOut(0.4, 0.7, w.rise()) * (1 - Easing.inOut(0.5, 0.82, w.f()));
        this.disc(0, 0.4, 0.55 * disc);
        cloud.cap();
        this.collar(cloud);
        Glows.paint(this.g, w.lean(), top + w.capThickness() * 0.55, w.capWidth() * 1.2, color(EffectLook.NUKE_FIRE_HOT),
                0.6 * Easing.inOut(0.06, 0.16, w.f()) * (1 - Easing.inOut(0.25, 0.7, w.f())));
        this.disc(180, 0.25, 0.8 * disc);
        ground.nearMound();
        this.embers();
        this.ball(top);
    }

    /** The first instant: a ball of white heat, there at once, which clears to show the fire gathering in it. */
    private void ball(double top) {
        double f = this.growth.f();
        double left = 1 - Easing.inOut(0.035, 0.13, f);
        double r = this.growth.grownCap() * (0.75 + 0.35 * Easing.out(f / 0.06));
        double y = -r * 0.2 - this.growth.cell() * this.growth.rise();
        Glows.paint(this.g, 0, y, r * 2, color(EffectLook.NUKE_FIRE_CORE), 1 - Easing.inOut(0.02, 0.2, f));
        this.layer(y, r, color(EffectLook.NUKE_FIRE_HOT), left * 0.9);
        this.layer(y, r * 0.9, color(EffectLook.NUKE_FIRE_CORE), left);
        this.layer(y, r * 0.74, Color.WHITE, left);
    }

    private void layer(double y, double r, Color color, double alpha) {
        this.fill(new Ellipse2D.Double(-r, y - r * 0.92, r * 2, r * 1.84), color, alpha);
    }

    /** Streaks of light thrown up and out of the flash. */
    private void rays(double top) {
        double k = this.growth.f() / 0.14;
        if (k >= 1) {
            return;
        }
        double cap = this.growth.grownCap();
        double far = 0.8 + 1.7 * Easing.out(k);
        for (int i = 0; i < RAYS; i++) {
            double a = Math.PI * (1.02 + 0.96 * ((i * 0.618) % 1));
            double from = far * cap * (0.8 + 0.4 * ((i * 0.37) % 1));
            double to = from + 0.8 * cap * (1 - k);
            double x = Math.cos(a);
            double y = Math.sin(a) * 0.8;
            this.fill(FlatShapes.sliver(x * from, top + y * from, x * to, top + y * to, 0.09 * cap * (1 - 0.5 * k)),
                    color(EffectLook.NUKE_FIRE_CORE), 0.9 * (1 - k));
        }
    }

    /** Burning pieces thrown out of the ball, up and back down inside the edge in an arc, each cooling as it flies. */
    private void embers() {
        for (int i = 0; i < EMBERS; i++) {
            double flight = 0.28 + 0.34 * Noise.of(this.seed, i + 100);
            double k = (this.growth.f() - 0.015) / flight;
            if (k <= 0 || k >= 1) {
                continue;
            }
            double angle = (i + Noise.of(this.seed, i + 130)) * Math.PI * 2 / EMBERS;
            double far = this.growth.edge() * (0.5 + 0.45 * Noise.of(this.seed, i + 160));
            double high = this.growth.cell() * (0.6 + 1.8 * Noise.of(this.seed, i + 190));
            double[] head = thrown(angle, far, high, k);
            double[] tail = thrown(angle, far, high, Math.max(0, k - TAIL));
            Color hot = BeingPainter.mix(color(EffectLook.NUKE_FIRE_CORE), color(EffectLook.NUKE_FIRE), k * 2);
            this.fill(FlatShapes.sliver(tail[0], tail[1], head[0], head[1], this.growth.cell() * 0.13 * (1 - 0.5 * k)),
                    BeingPainter.mix(hot, color(EffectLook.NUKE_COOLED_FOOT), k * 2 - 1), Math.min(1, (1 - k) * 4));
        }
    }

    /** Where what is thrown {@code far} out at {@code angle}, {@code high} at most, is at {@code k} of its flight. */
    private static double[] thrown(double angle, double far, double high, double k) {
        double out = far * (1 - Math.pow(1 - k, 1.5));
        return new double[] {Math.cos(angle) * out, Math.sin(angle) * out * 0.8 - 4 * high * k * (1 - k)};
    }

    /** The white-hot tongue the fire goes up on. */
    private void pillar() {
        NukeGrowth w = this.growth;
        double strength = Easing.inOut(0.05, 0.14, w.f()) * (1 - Easing.inOut(0.28, 0.5, w.f()));
        if (strength > 0) {
            double wide = w.stem() * 0.5;
            double high = -w.capHeight() * 0.9;
            Path2D.Double p = new Path2D.Double();
            p.moveTo(-wide, 0);
            p.quadTo(-wide * 0.8, high / 2, w.lean() * 0.3, high);
            p.quadTo(wide * 0.8, high / 2, wide, 0);
            p.closePath();
            this.fill(p, color(EffectLook.NUKE_FIRE_CORE), 0.9 * strength);
            Glows.paint(this.g, 0, -w.stem(), 2.4 * w.stem(), color(EffectLook.NUKE_FIRE_CORE), 0.7 * strength);
        }
    }

    /** How much of the stem there is: it comes out of the ball and goes before the last of the cap. */
    private double stemmed() {
        return Easing.inOut(0.04, 0.18, this.growth.rise()) * (1 - Easing.inOut(0.7, 0.92, this.growth.f()));
    }

    /** How much of its width the stem still has: at the end it thins out from its foot up. */
    private double thinned() {
        return 1 - 0.75 * Easing.inOut(0.58, 0.92, this.growth.f());
    }

    /** The stem: a column of flame in layers from a wide foot to a narrow neck, flaring into the cap, fire climbing it. */
    private void stem(NukeCloudArt cloud) {
        NukeGrowth w = this.growth;
        double alpha = this.stemmed();
        double thin = this.thinned();
        double foot = w.stem() * thin;
        double neck = foot * 0.5;
        double flare = w.capWidth() * 0.45 * thin;
        double off = w.capHeight() * 0.6 * (1 - thin);
        double high = w.capHeight() - w.capThickness() * 0.2 - off;
        Color outer = w.tone(0.05, 0.6);
        cloud.climbing(off, foot * 0.85, alpha * (1 - Easing.inOut(0.5, 0.64, w.f())));
        this.fill(this.column(-off, high, foot, neck, flare), w.shade(outer), alpha);
        this.fill(this.column(-off - foot * 0.1, high * 0.98, foot * 0.62, neck * 0.62, flare * 0.6), outer, alpha);
        this.fill(this.column(-off - foot * 0.2, high * 0.96, foot * 0.25, neck * 0.3, flare * 0.3),
                color(EffectLook.NUKE_FIRE_HOT), alpha * (1 - w.cool() * 0.7));
    }

    /** A tongue from a wide foot at {@code y} to a narrow neck, flaring into the cap {@code high} above. */
    private Path2D.Double column(double y, double high, double foot, double neck, double top) {
        double lean = this.growth.lean();
        double sway = Math.sin(this.growth.rolled() * 7) * neck * 0.35;
        double mx = lean * 0.45 + sway;
        double my = y - high * 0.5;
        double ty = y - high;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(-foot, y);
        p.curveTo(-foot * 0.45, y - high * 0.12, mx - neck, my + high * 0.1, mx - neck, my);
        p.curveTo(mx - neck, my - high * 0.25, lean - top * 0.6, ty + high * 0.1, lean - top, ty);
        p.lineTo(lean + top, ty);
        p.curveTo(lean + top * 0.6, ty + high * 0.1, mx + neck, my - high * 0.25, mx + neck, my);
        p.curveTo(mx + neck, my + high * 0.1, foot * 0.45, y - high * 0.12, foot, y);
        p.quadTo(0, y + foot * 0.25, -foot, y);
        p.closePath();
        return p;
    }

    /** The two puffs the stem flares into, over the cap's, which curl in under its rim behind them. */
    private void collar(NukeCloudArt cloud) {
        NukeGrowth w = this.growth;
        for (int side = -1; side <= 1; side += 2) {
            cloud.puff(w.lean() + side * w.capWidth() * 0.24, -w.capHeight() + w.capThickness() * 0.62,
                    w.capWidth() * 0.32 * this.thinned(), 0.08, 0.5, this.stemmed());
        }
    }

    /** The fire inside the cap, seen between its puffs. */
    private void heart() {
        NukeGrowth w = this.growth;
        double left = 1 - Easing.inOut(0.6, 0.8, w.f());
        double wide = w.capWidth() * (0.6 + 0.4 * left);
        double high = w.capThickness() * (0.6 + 0.4 * left);
        this.fill(new Ellipse2D.Double(w.lean() - wide * 0.74, -w.capHeight() - high * 0.6, wide * 1.48, high * 1.25),
                BeingPainter.mix(color(EffectLook.NUKE_FIRE_HOT), w.tone(0.3, 1), w.cool()), left);
        this.fill(new Ellipse2D.Double(w.lean() - wide * 0.45, -w.capHeight() - high * 0.4, wide * 0.9, high * 0.75),
                color(EffectLook.NUKE_FIRE_CORE), 0.9 * (1 - w.cool() * 1.4));
    }

    /**
     * Half of the thin disc of cloud round the stem, from {@code start} degrees, {@code warmed} toward the fire: the far
     * one, or the near one with its edge.
     */
    private void disc(int start, double warmed, double alpha) {
        if (alpha <= 0.01) {
            return;
        }
        NukeGrowth w = this.growth;
        double wide = w.capWidth() * (1.15 + 0.4 * Easing.out(w.f()));
        Arc2D.Double half = new Arc2D.Double(w.lean() * 0.55 - wide, -w.capHeight() * 0.55 - wide * 0.1, wide * 2, wide * 0.2, start,
                180, Arc2D.CHORD);
        this.fill(half, BeingPainter.mix(color(EffectLook.NUKE_DISC), color(EffectLook.NUKE_FIRE), warmed), alpha);
        if (start > 0) {
            half.setArcType(Arc2D.OPEN);
            this.g.setStroke(new BasicStroke((float) Math.max(1 / this.g.getTransform().getScaleX(), 0.02 * w.cell())));
            this.g.setColor(ColorAlpha.faded(color(EffectLook.NUKE_DISC), alpha * 1.1));
            this.g.draw(half);
        }
    }

    private void fill(Shape shape, Color color, double alpha) {
        if (alpha > 0.01) {
            this.g.setColor(ColorAlpha.faded(color, alpha));
            this.g.fill(shape);
        }
    }

    private static Color color(EffectLook look) {
        return EffectLooks.color(look);
    }
}
