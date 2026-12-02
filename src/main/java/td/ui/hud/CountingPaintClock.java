package td.ui.hud;

import td.ui.board.PaintClock;
import td.ui.render.PaintFamily;
import td.util.ThreadConfined;

import java.util.Arrays;

/** Adds up, family by family, the nanoseconds the board painter spends on each family since it was last reset. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CountingPaintClock implements PaintClock {

    private final long[] nanos = new long[PaintFamily.values().length];
    private PaintFamily entered = PaintFamily.GROUND_AND_FIELDS;
    private long enteredAt = 0;

    @Override
    public void enter(PaintFamily family) {
        this.entered = family;
        this.enteredAt = System.nanoTime();
    }

    @Override
    public void leave() {
        this.nanos[this.entered.ordinal()] += System.nanoTime() - this.enteredAt;
    }

    void reset() {
        Arrays.fill(this.nanos, 0);
    }

    long nanos(PaintFamily family) {
        return this.nanos[family.ordinal()];
    }
}
