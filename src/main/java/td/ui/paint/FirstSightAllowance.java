package td.ui.paint;

import td.util.ThreadConfined;

/**
 * How long one paint of the board may still spend painting pictures it has not kept yet. Every kept picture seen for
 * the first time draws from it, so a crowd and its effects first seen together cost a few frames a little each, not
 * one frame a lot. Outside a paint (a still render) it limits nothing.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class FirstSightAllowance {

    private static final FirstSightAllowance BOARD = new FirstSightAllowance();

    private boolean open;
    private long openedNanos;
    private long leftNanos;

    /** The allowance of the board's paint, the one every kept picture on the board draws from. */
    public static FirstSightAllowance board() {
        return BOARD;
    }

    /** Opens a paint that may spend {@code nanos} on first sights. */
    public void open(long nanos) {
        this.open = true;
        this.openedNanos = nanos;
        this.leftNanos = nanos;
    }

    /** Ends the paint: from now on nothing is limited. */
    public void close() {
        this.open = false;
    }

    /**
     * Whether a first sight estimated to take {@code nanos} may be painted now without passing the allowance. A paint
     * that has spent nothing yet affords one of any size: one larger than the whole allowance would otherwise wait in
     * every paint.
     */
    public boolean affords(long nanos) {
        return !this.open || this.leftNanos > 0 && (nanos <= this.leftNanos || this.leftNanos == this.openedNanos);
    }

    /** Counts {@code nanos} spent on a first sight, whether or not it was afforded. */
    public void spend(long nanos) {
        if (this.open) {
            this.leftNanos -= nanos;
        }
    }
}
