package td.tower.scorcher;

import td.util.ThreadConfined;

/**
 * The oil a Scorcher's flame burns. Its capacity is its owner's stat, so every call is handed the one that holds now: a
 * full tank stays full at any capacity, and one that isn't keeps what it holds, as far as that fits.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class OilTank {

    /** Oil within this of full or empty counts as it, which absorbs float error in a rate. */
    private static final double EPSILON = 1e-6;

    private double held;
    private boolean full = true;

    private OilTank() {
    }

    static OilTank full() {
        return new OilTank();
    }

    boolean isFull() {
        return this.full;
    }

    OilLevel level(double capacity) {
        return new OilLevel((float) this.heldOf(capacity), (float) capacity);
    }

    /** Takes {@code wanted} out, or what is left of it; the share of {@code wanted} that came. */
    float draw(double wanted, double capacity) {
        double before = this.heldOf(capacity);
        double drawn = Math.min(wanted, before);
        this.held = before - drawn < EPSILON ? 0 : before - drawn;
        this.full = false;
        return (float) (drawn / wanted);
    }

    boolean isEmpty() {
        return !this.full && this.held <= 0;
    }

    /** {@code oil} more; what does not fit is lost. */
    void refill(double oil, double capacity) {
        this.held = this.heldOf(capacity) + oil;
        this.full |= this.held >= capacity - EPSILON;
    }

    private double heldOf(double capacity) {
        return this.full ? capacity : Math.min(this.held, capacity);
    }
}
