package td.spell;

import td.util.ThreadConfined;

import java.util.function.BooleanSupplier;

/**
 * The one cast a round of a level's advanced spell, whichever that is in the act in play: locked until enough rounds are
 * won, then there once a round. Whether it was cast this round is fight state: a round sent again renews it. While
 * {@code endless} says so it is open and there whatever the round, and a cast doesn't spend the round's.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class RoundCast {

    private final BooleanSupplier endless;
    // Read by the render pulse's bar too: each is an independent scalar.
    private volatile boolean open;
    private volatile boolean spent;

    RoundCast(BooleanSupplier endless) {
        this.endless = endless;
    }

    boolean ready() {
        return this.open && !this.spent || this.endless.getAsBoolean();
    }

    /** Whether the level has not opened it yet. */
    boolean locked() {
        return !this.open && !this.endless.getAsBoolean();
    }

    void spend() {
        this.spent |= !this.endless.getAsBoolean();
    }

    /** Round {@code round}, counted from 0, is sent: open once {@code openAfter} rounds were won before it, and there again. */
    void roundSent(int round, int openAfter) {
        this.roundsDone(round, openAfter);
        this.spent = false;
    }

    /** {@code done} rounds are over, the last of them won: it opens once {@code openAfter} are. */
    void roundsDone(int done, int openAfter) {
        this.open = done >= openAfter;
    }

    /** A level unloaded or put back: locked until it learns how many rounds are over. */
    void clear() {
        this.open = false;
        this.spent = false;
    }
}
