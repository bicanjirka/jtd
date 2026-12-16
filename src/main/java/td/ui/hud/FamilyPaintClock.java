package td.ui.hud;

import td.ui.board.BoardStage;
import td.ui.board.PaintClock;
import td.ui.render.BoardDraw;
import td.ui.render.PaintFamily;
import td.util.ThreadConfined;

import java.util.EnumMap;
import java.util.Map;

/** Adds up, family by family, the nanoseconds the board painter spends on each family until it is asked. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class FamilyPaintClock implements PaintClock {

    private final long[] nanos = new long[PaintFamily.values().length];
    private PaintFamily entered = PaintFamily.GROUND_AND_FIELDS;
    private long enteredAt = 0;

    @Override
    public void enter(BoardStage stage) {
        this.enter(stage.family());
    }

    @Override
    public void enter(BoardDraw draw) {
        this.enter(PaintFamily.of(draw));
    }

    @Override
    public void leave() {
        this.nanos[this.entered.ordinal()] += System.nanoTime() - this.enteredAt;
    }

    /** The nanoseconds of every family since the last call, which starts the count anew. */
    public Map<PaintFamily, Long> take() {
        Map<PaintFamily, Long> taken = new EnumMap<>(PaintFamily.class);
        for (PaintFamily family : PaintFamily.values()) {
            taken.put(family, this.nanos[family.ordinal()]);
            this.nanos[family.ordinal()] = 0;
        }
        return taken;
    }

    private void enter(PaintFamily family) {
        this.entered = family;
        this.enteredAt = System.nanoTime();
    }
}
