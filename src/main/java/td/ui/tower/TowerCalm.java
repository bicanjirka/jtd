package td.ui.tower;

import td.tower.Tower;
import td.ui.paint.MomentLength;
import td.world.GameWorld;

import java.util.OptionalInt;

/**
 * How far the wave clock has woken each tower in one frame: it wakes as a wave starts and falls asleep as one ends, a
 * step after or before its neighbours, so a row of towers wakes as a ripple, never as one. Ice puts it to sleep.
 */
final class TowerCalm {

    /** A tower wakes as a wave starts and falls asleep as one ends over this long, neighbours a step apart. */
    private static final int WAKE_TICKS = MomentLength.LONG.ticks();
    private static final int RIPPLE_STEPS = 8;
    private static final int RIPPLE_TICKS = Math.max(1, MomentLength.FLICKER.ticks() / 2);

    private final GameWorld world;
    private final int gameTime;
    private final double interpolationAlpha;

    TowerCalm(GameWorld world, int gameTime, double interpolationAlpha) {
        this.world = world;
        this.gameTime = gameTime;
        this.interpolationAlpha = interpolationAlpha;
    }

    /** How awake {@code tower} is, 0..1. */
    float wakeOf(Tower tower) {
        float iced = TowerFrost.grown(this.world, tower, this.gameTime, this.interpolationAlpha);
        if (iced > 0f) {
            return 1f - iced;
        }
        int ripple = TowerSpriteFrameBuilder.seedOf(tower) % RIPPLE_STEPS * RIPPLE_TICKS;
        OptionalInt sinceEnd = this.world.waves().ticksSinceWaveEnded(this.gameTime);
        if (sinceEnd.isEmpty()) {
            return this.ramp(this.world.waves().tickOfWave(this.gameTime) - ripple);
        }
        return 1f - this.ramp(sinceEnd.getAsInt() - ripple);
    }

    /** How far {@code tower} has settled into the calm between waves, 0..1: never while ice holds it. */
    float calmOf(Tower tower) {
        return TowerFrost.grown(this.world, tower, this.gameTime, this.interpolationAlpha) > 0f ? 0f : 1f - this.wakeOf(tower);
    }

    private float ramp(int ticks) {
        return Math.clamp((ticks + (float) this.interpolationAlpha) / WAKE_TICKS, 0f, 1f);
    }
}
