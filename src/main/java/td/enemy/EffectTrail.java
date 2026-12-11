package td.enemy;

import td.effect.EffectKind;
import td.util.ThreadConfined;

import java.util.Set;

/** The kinds of effect one mob had in each of its last ticks, for what the frame build shows of them in its own time. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class EffectTrail {

    static final int TICKS = 128;

    // By tick, a bit for each kind by its ordinal.
    private final long[] kinds = new long[TICKS];
    private int ticks = 0;

    void add(Set<EffectKind> active) {
        long bits = 0;
        for (EffectKind kind : active) {
            bits |= 1L << kind.ordinal();
        }
        this.kinds[this.ticks % TICKS] = bits;
        this.ticks++;
    }

    /** Whether it had {@code kind} {@code back} ticks before the last one; not if that is longer ago than is remembered. */
    boolean had(EffectKind kind, int back) {
        int tick = this.ticks - 1 - back;
        return back < TICKS && tick >= 0 && (this.kinds[tick % TICKS] >> kind.ordinal() & 1) != 0;
    }
}
