package td.enemy;

import td.util.ThreadConfined;

import java.util.OptionalDouble;
import java.util.function.DoubleUnaryOperator;

/**
 * What a number of one mob was on the live ticks before now: written down every {@link #EVERY_TICKS}, as far back as the
 * longest rewind reaches.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class TickSamples {

    /** How often it is written down. */
    static final int EVERY_TICKS = 5;

    /** A ring: the sample written down as number {@code n} is at {@code n} of its length. */
    private final double[] kept = new double[RewindAction.LONGEST_TICKS / EVERY_TICKS + 1];
    private int written;

    void add(double value) {
        this.kept[this.written % this.kept.length] = value;
        this.written++;
    }

    boolean isEmpty() {
        return this.written == 0;
    }

    /** Whether it was being written down {@code ticks} ago, though that may be further back than it is kept. */
    boolean reaches(int ticks) {
        return this.indexOf(ticks) >= 0;
    }

    /** What it was about {@code ticks} ago, or the oldest still kept if that is further back; asked only once some is. */
    double ago(int ticks) {
        int oldest = Math.max(0, this.written - this.kept.length);
        return this.kept[Math.max(oldest, this.indexOf(ticks)) % this.kept.length];
    }

    /** What {@link #ago} will say once {@code more} are written down; empty where that is one of those still to come. */
    OptionalDouble agoAfter(int ticks, int more) {
        int oldest = Math.max(0, this.written + more - this.kept.length);
        int index = Math.max(oldest, this.indexOf(ticks) + more);
        return index < this.written ? OptionalDouble.of(this.kept[index % this.kept.length]) : OptionalDouble.empty();
    }

    /** Each sample becomes what {@code as} makes of it. */
    void restate(DoubleUnaryOperator as) {
        for (int i = 0; i < Math.min(this.written, this.kept.length); i++) {
            this.kept[i] = as.applyAsDouble(this.kept[i]);
        }
    }

    void clear() {
        this.written = 0;
    }

    private int indexOf(int ticks) {
        return this.written - 1 - Math.round((float) ticks / EVERY_TICKS);
    }
}
