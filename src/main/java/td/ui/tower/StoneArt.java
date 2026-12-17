package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.paint.EffectLooks;
import td.ui.paint.Glows;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.StandingMotif;
import td.ui.render.StoneDraw;

import java.awt.Graphics2D;

/** A Burst's thrown stone, with its shadow on the ground under it. */
final class StoneArt {

    private static final float RADIUS = 5f;
    /** A stone's step down its tone's ramp: greyer than fresh. */
    private static final int TONE = 5;
    /** A charged stone's halo and its sparks, in the stone's radius. */
    private static final float CHARGE_HALO = 3.4f;
    private static final float CHARGE_HALO_ALPHA = 0.6f;
    private static final float CHARGE_SPARK = 0.22f;
    /** A flint shard, a hard stone and a stone's spikes, in a plain stone's radius. */
    private static final float FLINT_SIZE = 4.4f;
    private static final float HARD_SIZE = 1.3f;
    private static final float SPIKE_SIZE = 2.2f;
    private static final int SPIKES = 3;
    /** A stone's shadow is this many of its radius wide, to each side. */
    private static final float SHADOW_WIDTH = 1.4f;

    private StoneArt() {
    }

    /** The shadow on the ground, then the stone over it, lifted along its arc. */
    static void paint(Graphics2D g2, StoneDraw stone, int scale, SceneLight light) {
        float radius = RADIUS * stone.size();
        LobShadow.paint(g2, stone.x(), stone.y(), radius * SHADOW_WIDTH * stone.shadowScale(), 1);
        stone(g2, stone.look(), stone.x(), stone.y() - stone.lift(), radius, scale, light);
    }

    /**
     * A thrown stone: a lit stone with a light top plane, so it reads on a grey floor, or the stone its node made it (a
     * dark shard, a stone set with spikes, a larger darker one); a charged one wears a blue halo and two sparks.
     */
    private static void stone(Graphics2D g2, EffectLook look, float x, float y, float radius, int scale,
                              SceneLight light) {
        boolean charged = look == EffectLook.ARC;
        if (charged) {
            Glows.paint(g2, x, y, radius * CHARGE_HALO, EffectLooks.color(EffectLook.ARC), CHARGE_HALO_ALPHA);
        }
        if (look == EffectLook.FLINT_STONE) {
            BeingStamps.paint(g2, StandingMotif.SHARD, look, 0, x, y, radius * FLINT_SIZE / scale,
                    scale, light, 1f);
        } else if (look == EffectLook.HARD_STONE || look == EffectLook.SHARP_STONE) {
            BeingStamps.paint(g2, StandingMotif.CHIP, look, 0, x, y,
                    radius * (look == EffectLook.HARD_STONE ? HARD_SIZE : 1) / scale, scale, light, 1f);
        } else {
            BeingStamps.paint(g2, StandingMotif.CHIP, EffectLook.STONE, TONE, x, y, radius / scale, scale,
                    light, 1f);
        }
        if (look == EffectLook.SHARP_STONE) {
            for (int i = 0; i < SPIKES; i++) {
                double a = Math.toRadians(-90 + 360.0 * i / SPIKES);
                BeingStamps.paint(g2, StandingMotif.SHARD, look, 0, (float) (x + radius * 0.7 * Math.cos(a)),
                        (float) (y + radius * 0.7 * Math.sin(a)), radius * SPIKE_SIZE / scale, scale, light, 1f, i);
            }
        }
        if (charged) {
            BeingStamps.paint(g2, StandingMotif.BEAD, EffectLook.ARC, 0, x + radius * 0.7f, y - radius * 0.6f,
                    radius * CHARGE_SPARK / scale, scale, light, 1f);
            BeingStamps.paint(g2, StandingMotif.BEAD, EffectLook.ARC, 0, x - radius * 0.6f, y + radius * 0.5f,
                    radius * CHARGE_SPARK * 0.8f / scale, scale, light, 1f);
        }
    }
}
