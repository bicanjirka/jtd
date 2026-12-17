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
 * the blast's edge ({@link NukeGroundArt}); the ball becomes a cap of large rolling puffs ({@link NukeCloudArt}), lit from
 * inside, which tears itself off the ground and climbs on a stem of flame; then it cools, darkens and comes apart, and the
 * burnt ground goes last. All in flat tones from a deep red foot to a white-hot core.
 * <p>
 * Every part is filled anew each frame from where the blast's progress puts it ({@link NukeGrowth}), so it moves by less
 * than a pixel and cools without a step, as no kept picture could; only its glows are kept. A Nuke is rare, so it may
 * cost a few milliseconds of its frame.
 */
final class NukeBlastArt {

    private static final int RAYS = 16;
    private static final int EMBERS = 16;
    /** How far back along its way an ember's tail ends, as a share of its flight. */
    private static final double TAIL = 0.15;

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
        Glows.paint(this.g, w.lean(), top, w.capWidth() * 1.9, color(EffectLook.NUKE_FIRE),
                0.6 * w.cloudGlow());
        this.rays(top);
        ground.mound();
        this.pillar();
        this.stem(cloud);
        this.heart();
        ground.nearMound();
        this.disc(0, 0.4, 0.55 * w.disc());
        this.embers();
        Glows.paint(this.g, 0, top, w.grownCap() * 1.9, color(EffectLook.NUKE_FIRE_CORE), w.flashGlow());
        this.ball();
        cloud.cap();
        Glows.paint(this.g, w.lean(), top + w.capThickness() * 0.55, w.capWidth() * 1.2, color(EffectLook.NUKE_FIRE_HOT),
                0.45 * w.underside());
        this.disc(180, 0.25, 0.8 * w.disc());
    }

    /** The first instant: a ball of white heat, there at once, which the cap's puffs come out of, as white at first as it is. */
    private void ball() {
        NukeGrowth w = this.growth;
        double r = w.ball();
        if (r > 0) {
            Color rim = BeingPainter.mix(color(EffectLook.NUKE_FIRE_CORE), color(EffectLook.NUKE_FIRE_HOT), w.ballRim());
            this.layer(r, rim);
            this.layer(r * 0.94, BeingPainter.mix(rim, w.flash(), 0.6));
            this.layer(r * 0.86, w.flash());
        }
    }

    private void layer(double r, Color color) {
        this.fill(new Ellipse2D.Double(-r, -this.growth.ballHeight() - r * 0.92, r * 2, r * 1.84), color, 1);
    }

    /** Streaks of light thrown up and out of the flash. */
    private void rays(double top) {
        double k = this.growth.raysFlown();
        if (k >= 1) {
            return;
        }
        double cap = this.growth.grownCap();
        for (int i = 0; i < RAYS; i++) {
            double a = Math.PI * (1.02 + 0.96 * ((i * 0.618) % 1));
            double from = (0.8 * cap + (this.growth.edge() - 0.8 * cap) * 0.85 * Easing.out(k)) * (0.75 + 0.25 * ((i * 0.37) % 1));
            double large = 0.45 + 0.9 * ((i * 0.7549) % 1);
            double to = from + 0.85 * cap * large * (1 - k);
            double x = Math.cos(a);
            double y = Math.sin(a) * 0.8;
            this.fill(FlatShapes.sliver(x * from, top + y * from, x * to, top + y * to, 0.1 * cap * large * (1 - k)),
                    BeingPainter.mix(Color.WHITE, color(EffectLook.NUKE_FIRE_HOT), k), 1);
        }
    }

    /** Burning pieces thrown out of the ball, up and back down inside the edge in an arc, each burning up as it flies. */
    private void embers() {
        for (int i = 0; i < EMBERS; i++) {
            double k = this.growth.emberFlown(Noise.of(this.seed, i + 100));
            if (k <= 0 || k >= 1) {
                continue;
            }
            double angle = (i + Noise.of(this.seed, i + 130)) * Math.PI * 2 / EMBERS;
            double far = this.growth.edge() * (0.5 + 0.45 * Noise.of(this.seed, i + 160));
            double high = this.growth.cell() * (0.6 + 1.8 * Noise.of(this.seed, i + 190));
            double[] head = thrown(angle, far, high, k);
            double[] tail = thrown(angle, far, high, Math.max(0, k - TAIL * (1 - k)));
            Color hot = BeingPainter.mix(color(EffectLook.NUKE_FIRE_CORE), color(EffectLook.NUKE_FIRE_HOT), k * 2);
            this.fill(FlatShapes.sliver(tail[0], tail[1], head[0], head[1], this.growth.cell() * 0.08 * (1 - k * k)),
                    BeingPainter.mix(hot, color(EffectLook.NUKE_FIRE), k * 2 - 1), 1);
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
        double strength = w.pillar();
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

    /**
     * The stem: a column of flame in layers from a wide foot to a narrow neck, flaring into the cap, fire climbing it. At
     * the end it lets go of the ground and goes up into the cap, its foot drawn round behind it.
     */
    private void stem(NukeCloudArt cloud) {
        NukeGrowth w = this.growth;
        double alpha = w.stemLeft();
        double gone = w.swallowed();
        if (alpha <= 0) {
            return;
        }
        double foot = w.stem() * (1 - 0.7 * gone);
        double neck = w.stem() * 0.5;
        double flare = w.capWidth() * 0.45 * (1 - 0.6 * gone);
        double top = w.capHeight() - w.capThickness() * 0.2;
        double off = top * 0.95 * gone;
        double high = top - off;
        Color outer = w.tone(0.05, 0.6);
        cloud.climbing(off);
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
        double round = foot * (0.12 + 0.8 * Easing.clamp01(this.growth.swallowed() * 4));
        p.curveTo(foot, y + round, -foot, y + round, -foot, y);
        p.closePath();
        return p;
    }

    /** The fire inside the cap, seen between its puffs. */
    private void heart() {
        NukeGrowth w = this.growth;
        double left = w.heart();
        double wide = w.capWidth() * left;
        double high = w.capThickness() * left;
        this.fill(new Ellipse2D.Double(w.lean() - wide * 0.74, -w.capHeight() - high * 0.6, wide * 1.48, high * 1.25),
                BeingPainter.mix(color(EffectLook.NUKE_FIRE_HOT), w.tone(0.3, 1), w.cool()), 1);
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
