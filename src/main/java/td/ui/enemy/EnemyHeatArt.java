package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.being.BeingStamps;
import td.ui.being.BodyExtent;
import td.ui.being.Heat;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.EffectLook;
import td.ui.render.EnemyHeatDraw;
import td.ui.render.StandingMotif;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Paints an enemy caught in fire: heat pooling on the side the fire comes from, a tongue of flame licking round each
 * flank and streaming off downstream, the body darkened and ringed by a rim as hot as the fire, and embers rising off
 * it. Everything is a kept picture: the body in its heat coat, each lick in one of two flickers for each bearing, the
 * pool of heat, the embers.
 */
final class EnemyHeatArt {

    /** The bearings a lick is kept for: the fire's direction snaps to the nearest. */
    private static final int BEARINGS = 16;
    /** Sizes are kept in steps of this many to a doubling. */
    private static final double SIZE_STEPS_PER_DOUBLING = 8;
    /** How fast a lick flickers between its two shapes, in flickers a second. */
    private static final double FLICKERS_PER_SECOND = 3.5;
    /** How many embers rise off a burning body at once, and how many a second each rises. */
    private static final int EMBERS = 3;
    private static final double EMBER_RISES_PER_SECOND = 1.1;
    private static final float EMBER_CELLS = 0.012f;
    private static final int LICK_POINTS = 14;
    /** Where the heat pools, how wide, and how strong at the coolest. */
    private static final double POOL_OUT = 0.9;
    private static final double POOL_REACH = 1.2;
    private static final double POOL_ALPHA = 0.5;
    private static final float POOL_INNER = 0.4f;
    /** How far a lick's colour is from the fire's middle toward the heat's rim, and how opaque it starts. */
    private static final double LICK_HEAT = 0.6;
    private static final int LICK_ALPHA = 230;

    private EnemyHeatArt() {
    }

    /**
     * One lick's picture: {@code steps} holds its side, the fire's bearing, how hot (two steps), which flicker and its
     * size, a byte each; {@code soul} its fire.
     */
    private record Lick(long steps, boolean soul) {

        static Lick of(int side, int bearing, int hot, int flicker, int sizeStep, boolean soul) {
            return new Lick((side + 1) | bearing << 8 | hot << 16 | flicker << 24 | (long) (sizeStep & 0xff) << 32, soul);
        }

        int side() {
            return (int) (this.steps & 0xff) - 1;
        }

        int bearing() {
            return (int) (this.steps >> 8 & 0xff);
        }

        int hot() {
            return (int) (this.steps >> 16 & 0xff);
        }

        int flicker() {
            return (int) (this.steps >> 24 & 0xff);
        }
    }

    /** The heat pooling on a body's front: its heat step, its fire and its size. */
    private record Pool(int step, boolean soul, int sizeStep) {
    }

    static void paint(Graphics2D g2, EnemyHeatDraw draw, int scale, SceneLight light) {
        BodyExtent extent = EnemyLooks.extent(draw.body().look(), draw.body().rank());
        float x = draw.body().x();
        float y = draw.body().y() - draw.body().scale() * extent.centre();
        int sizeStep = sizeStep(draw.body().scale() * extent.reach());
        double size = keptSize(sizeStep);
        int bearing = Math.floorMod(Math.round((float) (Math.atan2(draw.fromY() - y, draw.fromX() - x)
                / (2 * Math.PI) * BEARINGS)), BEARINGS);
        double toward = bearing * 2 * Math.PI / BEARINGS;
        Heat heat = Heat.of(draw.heat(), draw.soul());
        pool(g2, heat, x, y, toward, sizeStep, size);
        if (draw.licks()) {
            // Two flickers only, so a crowd walks few pictures; each enemy flickers on its own beat, from how far it walked.
            double beat = draw.seconds() * FLICKERS_PER_SECOND + draw.body().walked() / Math.max(1f, draw.body().scale());
            int flicker = Math.floorMod((int) Math.floor(beat), 2);
            int hot = heat.step() >= Heat.STEPS / 2 ? 1 : 0;
            for (int side = -1; side <= 1; side += 2) {
                lick(g2, Lick.of(side, bearing, hot, flicker, sizeStep, draw.soul()), x, y, size);
            }
        }
        EnemySprites.paintHeat(g2, draw.body(), heat, light);
        embers(g2, draw, heat, x, y, toward, size, scale, light);
    }

    private static int sizeStep(double size) {
        return (int) Math.round(Math.log(Math.max(1, size)) / Math.log(2) * SIZE_STEPS_PER_DOUBLING);
    }

    private static double keptSize(int sizeStep) {
        return Math.pow(2, sizeStep / SIZE_STEPS_PER_DOUBLING);
    }

    /** A soft glow of the heat's colour on the side the fire comes from. */
    private static void pool(Graphics2D g2, Heat heat, float x, float y, double toward, int sizeStep, double size) {
        float radius = (float) (size * POOL_REACH);
        float alpha = (float) (POOL_ALPHA * Math.min(1, heat.share() + 0.3));
        Stamps.paint(g2, new Pool(heat.step(), heat.soul(), sizeStep), (float) (x + Math.cos(toward) * size * POOL_OUT),
                (float) (y + Math.sin(toward) * size * POOL_OUT), radius, g -> {
                    Color rim = heat.rim();
                    g.setPaint(new RadialGradientPaint(0f, 0f, radius, new float[] {0f, POOL_INNER, 1f},
                            new Color[] {ColorAlpha.withAlpha(rim, Math.round(alpha * 255)),
                                    ColorAlpha.withAlpha(rim, Math.round(alpha * 0.45f * 255)), ColorAlpha.withAlpha(rim, 0)}));
                    g.fill(new Ellipse2D.Float(-radius, -radius, radius * 2, radius * 2));
                });
    }

    /**
     * One tongue of flame splitting off the front of a body of {@code size} at {@code x, y}, licking round its side and
     * streaming away downstream, kept cropped to itself.
     */
    private static void lick(Graphics2D g2, Lick lick, float x, float y, double size) {
        double toward = lick.bearing() * 2 * Math.PI / BEARINGS;
        double down = toward + Math.PI;
        double phase = Math.PI / 2 + lick.flicker() * Math.PI;
        int side = lick.side();
        double wobble = Math.sin(phase + side * 1.9);
        double start = toward + side * 0.3;
        double flank = toward + side * (Math.PI / 2 + 0.15);
        double length = size * (2.0 + 0.35 * wobble);
        double ax = Math.cos(start) * size * 0.85;
        double ay = Math.sin(start) * size * 0.85;
        double bx = Math.cos(flank) * size * 1.12;
        double by = Math.sin(flank) * size * 1.12;
        double ex = bx + Math.cos(down + side * 0.18) * length;
        double ey = by + Math.sin(down + side * 0.18) * length;
        double root = size * 0.34;
        double margin = root + size * 0.12;
        Stamps.paint(g2, lick, x, y, Math.min(ax, Math.min(bx, ex)) - margin, Math.min(ay, Math.min(by, ey)) - margin,
                Math.max(ax, Math.max(bx, ex)) + margin, Math.max(ay, Math.max(by, ey)) + margin, g -> {
                    Path2D.Double path = lickPath(ax, ay, bx, by, ex, ey, root, size, phase, side);
                    EffectLook fire = lick.soul() ? EffectLook.SOUL_FIRE : EffectLook.FIRE;
                    Color hot = new Heat(lick.hot() * (Heat.STEPS - 2), lick.soul()).rim();
                    Color front = BeingPainter.mix(EffectLooks.tone(fire, EffectLooks.TONE_STEPS - 1), hot, LICK_HEAT);
                    g.setPaint(new GradientPaint((float) (Math.cos(toward) * size * POOL_OUT),
                            (float) (Math.sin(toward) * size * POOL_OUT), ColorAlpha.withAlpha(front, LICK_ALPHA),
                            (float) (Math.cos(down) * size * 3), (float) (Math.sin(down) * size * 3),
                            ColorAlpha.withAlpha(EffectLooks.tone(fire, 0), 0)));
                    g.fill(path);
                });
    }

    /** The lick along the curve from {@code a} round {@code b} to {@code e}, as wide as {@code root} near its start. */
    private static Path2D.Double lickPath(double ax, double ay, double bx, double by, double ex, double ey, double root,
            double size, double phase, int side) {
        double[] leftX = new double[LICK_POINTS + 1];
        double[] leftY = new double[LICK_POINTS + 1];
        double[] rightX = new double[LICK_POINTS + 1];
        double[] rightY = new double[LICK_POINTS + 1];
        for (int i = 0; i <= LICK_POINTS; i++) {
            double u = (double) i / LICK_POINTS;
            double px = (1 - u) * (1 - u) * ax + 2 * (1 - u) * u * bx + u * u * ex;
            double py = (1 - u) * (1 - u) * ay + 2 * (1 - u) * u * by + u * u * ey;
            double dx = 2 * (1 - u) * (bx - ax) + 2 * u * (ex - bx);
            double dy = 2 * (1 - u) * (by - ay) + 2 * u * (ey - by);
            double len = Math.max(1e-6, Math.hypot(dx, dy));
            double nx = -dy / len;
            double ny = dx / len;
            double sway = Math.sin(phase * 1.2 + u * 7 + side) * size * 0.12 * u;
            px += nx * sway;
            py += ny * sway;
            // Narrow where it splits off the body, so its root never shows past a body narrower than its reach.
            double w = root * Math.pow(1 - u, 0.8) * (0.2 + 0.8 * Math.sin(Math.PI * Math.min(1, u * 1.6)));
            leftX[i] = px + nx * w;
            leftY[i] = py + ny * w;
            rightX[i] = px - nx * w;
            rightY[i] = py - ny * w;
        }
        Path2D.Double path = new Path2D.Double();
        path.moveTo(leftX[0], leftY[0]);
        for (int i = 1; i <= LICK_POINTS; i++) {
            path.lineTo(leftX[i], leftY[i]);
        }
        for (int i = LICK_POINTS; i >= 0; i--) {
            path.lineTo(rightX[i], rightY[i]);
        }
        path.closePath();
        return path;
    }

    /** A few embers rising off the body, drifting downstream, cooling and shrinking as they go. */
    private static void embers(Graphics2D g2, EnemyHeatDraw draw, Heat heat, float x, float y, double toward,
            double size, int scale, SceneLight light) {
        double down = toward + Math.PI;
        EffectLook tone = heat.soul() ? EffectLook.SOUL_EMBER : EffectLook.EMBER;
        double offset = draw.body().walked() / Math.max(1f, draw.body().scale()) * 0.1;
        for (int i = 0; i < EMBERS; i++) {
            double life = draw.seconds() * EMBER_RISES_PER_SECOND + (double) i / EMBERS + offset;
            double rise = life - Math.floor(life);
            float ex = (float) (x + (i - 1) * size * 0.6 + Math.cos(down) * rise * 0.4 * scale);
            float ey = (float) (y - size * (0.5 + 0.6 * rise));
            BeingStamps.paint(g2, StandingMotif.BEAD, tone, (int) Math.round(rise * (EffectLooks.TONE_STEPS - 1)), ex,
                    ey, (float) (EMBER_CELLS * (1 - 0.5 * rise)), scale, light, (float) Math.min(1, (1 - rise) * 4));
        }
    }
}
