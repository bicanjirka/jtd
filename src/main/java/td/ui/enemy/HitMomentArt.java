package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.being.BeingStamps;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.MarkerLooks;
import td.ui.paint.SceneLight;
import td.ui.render.CritSparkDraw;
import td.ui.render.EffectLook;
import td.ui.render.MissMarkDraw;
import td.ui.render.StandingMotif;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * Paints what a hit was, as a moment at the body: a crit's four shards of light bursting off it, gone in a beat; a miss,
 * the shot whipping past and a puff of dust where it lands. Both are sized by the board's cell, so they keep their size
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

    /** A miss, in cells: where the shot starts left of the body's right side and where it ends past it. */
    private static final float WHIP_FROM = 1.7f;
    private static final float WHIP_TO = 0.45f;
    private static final float WHIP_TAIL = 0.6f;
    private static final float WHIP_WIDTH = 0.06f;
    private static final float WHIP_RISE = 0.08f;
    /** The share of the moment the shot takes to pass; the dust rises from then on. */
    private static final float WHIP_SHARE = 0.4f;
    private static final float DUST_AT = 0.55f;
    private static final float DUST_SIZE = 0.09f;
    private static final float DUST_GROWTH = 0.07f;
    private static final float DUST_ALPHA = 0.85f;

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

    static void miss(Graphics2D g2, MissMarkDraw miss) {
        float progress = Math.clamp(miss.fadeProgress(), 0f, 1f);
        float cell = miss.cell();
        float y = miss.y() - cell * WHIP_RISE;
        if (progress < WHIP_SHARE) {
            float run = (float) Easing.out(progress / WHIP_SHARE);
            float head = miss.x() - cell * WHIP_FROM + cell * (WHIP_FROM + WHIP_TO) * run;
            Color streak = EffectLooks.tone(EffectLook.MISS_DUST, 0);
            g2.setColor(ColorAlpha.withAlpha(BeingPainter.mix(streak, Color.WHITE, 0.4f), Math.round(230 * (1f - run * 0.6f))));
            g2.fill(sliver(head - cell * WHIP_TAIL / 2, y, 1f, 0f, cell * WHIP_TAIL, cell * WHIP_WIDTH));
        }
        if (progress >= WHIP_SHARE * 0.8f) {
            float rise = Math.clamp((progress - WHIP_SHARE * 0.8f) / (1f - WHIP_SHARE * 0.8f), 0f, 1f);
            int step = Math.round(rise * (EffectLooks.TONE_STEPS - 1) / 2f);
            BeingStamps.paint(g2, StandingMotif.PUFF, EffectLook.MISS_DUST, step, miss.x() + cell * DUST_AT,
                    miss.y() - cell * DUST_GROWTH * rise, DUST_SIZE + DUST_GROWTH * rise, Math.max(1, Math.round(cell)),
                    SceneLight.none(), DUST_ALPHA * (1f - rise));
        }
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
