package td.ui.enemy;

import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.render.CritSparkDraw;
import td.ui.render.EffectLook;
import td.ui.render.MissMarkDraw;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Paints what a hit was, as a moment at the body: a crit's three spikes leaping off it, gone in a beat; a miss,
 * the shot slipping round it and off. Both are sized by the board's cell, so they keep their size
 * against the body at every zoom.
 */
final class HitMomentArt {

    /** A crit's three spikes: how far apart they point, in radians, and how long and wide each is, in cells. */
    private static final double SPIKE_SPREAD = 0.56;
    private static final double[] SPIKE_LONG = {0.2, 0.32, 0.2};
    private static final double[] SPIKE_WIDE = {0.085, 0.115, 0.085};
    /** How far they fly off what they start at, in cells. */
    private static final double SPIKE_FLIGHT = 0.16;
    /** The shares of the moment they leap out over and thin over, and how much of a spike its light core is. */
    private static final double SPIKE_LEAPS = 0.3;
    private static final double SPIKE_THINS = 0.2;
    private static final double SPIKE_CORE = 0.5;

    /** A miss: how far off the body the shot passes and how broad it is, in cells, and its way round the body, in radians. */
    private static final double SLIP_OFF = 0.13;
    private static final double SLIP_WIDE = 0.085;
    private static final double SLIP_FROM = -1.25;
    private static final double SLIP_TO = 0.95;
    /** Its second, shorter line: how far outside the first, how long and broad against it, and how much later. */
    private static final double ECHO_OFF = 0.15;
    private static final double ECHO_SHARE = 0.55;
    private static final double ECHO_LATE = 0.08;
    /** The shares of the moment its head runs and its tail follows over. */
    private static final double HEAD_RUNS = 0.45;
    private static final double TAIL_FROM = 0.22;
    private static final double TAIL_TO = 0.95;
    private static final int SLIP_STEPS = 14;
    /** How far the dark edge stands out round it, in cells. */
    private static final double SLIP_EDGE = 0.03;

    private HitMomentArt() {
    }

    /** A crit: three spikes that leap off the body in a fan, the middle one longest, and thin to nothing as they fly. */
    static void crit(Graphics2D g2, CritSparkDraw spark) {
        double progress = Easing.clamp01(spark.progress());
        double left = 1 - Easing.inOut(SPIKE_THINS, 1, progress);
        if (left <= 0) {
            return;
        }
        double leap = 0.55 + 0.45 * Easing.out(progress / SPIKE_LEAPS);
        double flown = SPIKE_FLIGHT * spark.cell() * Easing.out(progress);
        Path2D.Double whole = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double core = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i < SPIKE_LONG.length; i++) {
            double angle = spark.toward() + (i - 1) * SPIKE_SPREAD;
            double off = flown + 1 / Math.hypot(Math.cos(angle) / spark.wide(), Math.sin(angle) / spark.high());
            double length = SPIKE_LONG[i] * spark.cell() * leap * (0.4 + 0.6 * left);
            double wide = SPIKE_WIDE[i] * spark.cell() * left;
            whole.append(spike(spark, angle, off, length, wide), false);
            core.append(spike(spark, angle, off, length * 0.72, wide * SPIKE_CORE), false);
        }
        g2.setColor(EffectLooks.color(EffectLook.CRIT));
        g2.fill(whole);
        g2.setColor(EffectLooks.color(EffectLook.CRIT_LIT));
        g2.fill(core);
    }

    /** One spike {@code off} the body's middle along {@code angle}: broad near its foot, drawn out to a point. */
    private static Path2D.Double spike(CritSparkDraw spark, double angle, double off, double length, double wide) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double x = spark.x() + cos * off;
        double y = spark.y() + sin * off;
        double bx = x + cos * length * 0.25;
        double by = y + sin * length * 0.25;
        return FlatShapes.polygon(new double[] {x, y}, new double[] {bx - sin * wide / 2, by + cos * wide / 2},
                new double[] {x + cos * length, y + sin * length}, new double[] {bx + sin * wide / 2, by - cos * wide / 2});
    }

    /** A dodged shot: one crisp line that slips round the body on its right and off, and a shorter one outside it. */
    static void miss(Graphics2D g2, MissMarkDraw miss) {
        slip(g2, miss, miss.fadeProgress(), SLIP_OFF, 1);
        slip(g2, miss, miss.fadeProgress() - ECHO_LATE, SLIP_OFF + ECHO_OFF, ECHO_SHARE);
    }

    /** One line of it {@code off} the body, {@code share} of a whole one: its head runs ahead, its tail catches up. */
    private static void slip(Graphics2D g2, MissMarkDraw miss, double progress, double off, double share) {
        double head = Easing.out(progress / HEAD_RUNS);
        double tail = Easing.inOut(TAIL_FROM, TAIL_TO, progress);
        if (progress <= 0 || head - tail < 0.01) {
            return;
        }
        double r = miss.radius() + off * miss.cell();
        double middle = (SLIP_FROM + SLIP_TO) / 2;
        double start = middle + (SLIP_TO - SLIP_FROM) * share * (tail - 0.5);
        double end = middle + (SLIP_TO - SLIP_FROM) * share * (head - 0.5);
        double wide = SLIP_WIDE * miss.cell() * share * (1 - 0.5 * tail);
        double edge = SLIP_EDGE * miss.cell() * Math.min(1, (head - tail) * 3);
        wide *= Math.min(1, (head - tail) * 3);
        g2.setColor(ColorAlpha.faded(EffectLooks.color(EffectLook.MISS_EDGE), 0.7));
        g2.fill(crescent(miss, r, start - edge / r, end + edge / r, wide + 2 * edge));
        g2.setColor(EffectLooks.color(EffectLook.MISS));
        g2.fill(crescent(miss, r, start, end, wide));
    }

    /** A curved line round the body, thin at its tail and broadest near its head. */
    private static Path2D.Double crescent(MissMarkDraw miss, double r, double start, double end, double wide) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i <= SLIP_STEPS * 2; i++) {
            boolean out = i <= SLIP_STEPS;
            double t = (double) (out ? i : SLIP_STEPS * 2 - i) / SLIP_STEPS;
            double angle = start + (end - start) * t;
            double half = wide / 2 * Math.sin(Math.PI * Math.pow(t, 1.8));
            double far = r + (out ? half : -half);
            FlatShapes.to(path, miss.x() + Math.cos(angle) * far, miss.y() + Math.sin(angle) * far);
        }
        path.closePath();
        return path;
    }
}
