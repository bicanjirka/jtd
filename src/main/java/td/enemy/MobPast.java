package td.enemy;

import td.effect.EffectKind;
import td.util.ThreadConfined;

import java.util.Set;

/**
 * What one mob had on it and how far it had walked as of each of its last ticks, for what the frame build shows of them
 * in its own time.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobPast {

    static final int TICKS = 128;
    private static final int WALK_TICKS = 32;

    private static final MobPast NONE = new MobPast(0, 0);

    /** By tick, a bit for each kind of effect by its ordinal. */
    private final long[] kinds;
    private final double[] walked;
    private int effectTicks;
    private int walkTicks;

    private MobPast(int ticks, int steps) {
        this.kinds = new long[ticks];
        this.walked = new double[steps];
    }

    /** That of one whose past is told. */
    static MobPast told() {
        return new MobPast(TICKS, WALK_TICKS);
    }

    /** That of one whose past nothing asks for: it keeps nothing. */
    static MobPast untold() {
        return NONE;
    }

    void addEffects(Set<EffectKind> active) {
        if (this == NONE) {
            return;
        }
        long bits = 0;
        for (EffectKind kind : active) {
            bits |= 1L << kind.ordinal();
        }
        this.kinds[this.effectTicks % TICKS] = bits;
        this.effectTicks++;
    }

    void addWalk(double distance) {
        if (this == NONE) {
            return;
        }
        this.walked[this.walkTicks % WALK_TICKS] = distance;
        this.walkTicks++;
    }

    /** Whether it had {@code kind} {@code back} ticks before the last one; not if that is longer ago than is remembered. */
    boolean had(EffectKind kind, int back) {
        int tick = this.effectTicks - 1 - back;
        return back < TICKS && tick >= 0 && (this.kinds[tick % TICKS] >> kind.ordinal() & 1) != 0;
    }

    /** How far it had walked {@code back} ticks before the last one, or as long ago as is remembered; 0 before its first. */
    double walkedBefore(int back) {
        int tick = this.walkTicks - 1 - Math.min(back, WALK_TICKS - 1);
        return tick < 0 ? 0 : this.walked[tick % WALK_TICKS];
    }
}
