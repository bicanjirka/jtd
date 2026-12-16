package td.ui.hud;

import td.ui.board.BoardStage;
import td.ui.board.PaintClock;
import td.ui.render.BoardDraw;
import td.util.ThreadConfined;

import java.util.HashMap;
import java.util.Map;

/**
 * Adds up what the board painter spends on each kind of draw (a draw record's class, or a stage) until it is asked.
 * Finding the kind is done outside the time it counts.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class DrawKindPaintClock implements PaintClock {

    private Map<String, KindTime> times = new HashMap<>();
    private String entered = "";
    private long enteredAt = 0;

    /** The draws of one kind in one paint, and the nanoseconds they took together. */
    public record KindTime(long nanos, int draws) {

        private KindTime plus(KindTime other) {
            return new KindTime(this.nanos + other.nanos, this.draws + other.draws);
        }
    }

    @Override
    public void enter(BoardStage stage) {
        this.enter(stage.name());
    }

    @Override
    public void enter(BoardDraw draw) {
        this.enter(draw.getClass().getSimpleName());
    }

    @Override
    public void leave() {
        this.times.merge(this.entered, new KindTime(System.nanoTime() - this.enteredAt, 1), KindTime::plus);
    }

    /** The time of every kind painted since the last call, which starts the count anew. */
    public Map<String, KindTime> take() {
        Map<String, KindTime> taken = this.times;
        this.times = new HashMap<>();
        return taken;
    }

    private void enter(String kind) {
        this.entered = kind;
        this.enteredAt = System.nanoTime();
    }
}
