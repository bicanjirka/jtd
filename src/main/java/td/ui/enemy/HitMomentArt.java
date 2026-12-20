package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.render.CritSparkDraw;
import td.ui.render.EffectLook;
import td.ui.render.MissMarkDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Paints what a hit was, as a moment at the body: a crit's four shards of light bursting off it, gone in a beat; a miss,
 * the shot slipping round it and off. Both are sized by the board's cell, so they keep their size
 * against the body at every zoom.
 */
final class HitMomentArt {

    private static final int SHARDS = 4;
    /** A crit's shards, in its own scale: how far they start out and fly, how long and how wide they are. */
    private static final float SHARD_FROM = 0.45f;
    private static final float SHARD_FLIGHT = 1.5f;
    private static final float SHARD_LENGTH = 0.6f;
    private static final float SHARD_WIDTH = 0.2f;
    private static final float FLASH_REACH = 1.6f;
    private static final float FLASH_ALPHA = 0.7f;
    private static final float WARM = 0.25f;
    private static final Color WARM_LIGHT = new Color(0xffe6a0);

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

    static void crit(Graphics2D g2, CritSparkDraw spark) {
        float progress = Math.clamp(spark.fadeProgress(), 0f, 1f);
        float fade = 1f - progress;
        Color light = MarkerLooks.color(spark.look());
        Glows.paint(g2, spark.x(), spark.y(), spark.scale() * FLASH_REACH * (0.6f + 0.4f * fade), WARM_LIGHT,
                FLASH_ALPHA * fade * fade);
        float out = (float) Easing.out(progress);
        float length = spark.scale() * SHARD_LENGTH * (1f - 0.5f * progress);
        float width = length * SHARD_WIDTH / SHARD_LENGTH;
        Color shard = ColorAlpha.withAlpha(BeingPainter.mix(light, WARM_LIGHT, WARM), Math.round(255 * fade * fade));
        g2.setColor(shard);
        for (int i = 0; i < SHARDS; i++) {
            double angle = spark.rotation() + i * Math.PI * 2 / SHARDS;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            float near = spark.scale() * (SHARD_FROM + SHARD_FLIGHT * out);
            g2.fill(sliver(spark.x() + cos * near, spark.y() + sin * near, cos, sin, length, width));
        }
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

    /** A thin shard {@code length} long round {@code x, y} along ({@code cos}, {@code sin}), widest in its middle. */
    private static Path2D.Float sliver(float x, float y, float cos, float sin, float length, float width) {
        float hx = cos * length / 2;
        float hy = sin * length / 2;
        float wx = -sin * width / 2;
        float wy = cos * width / 2;
        Path2D.Float path = new Path2D.Float();
        path.moveTo(x - hx, y - hy);
        path.lineTo(x + wx, y + wy);
        path.lineTo(x + hx, y + hy);
        path.lineTo(x - wx, y - wy);
        path.closePath();
        return path;
    }

}
