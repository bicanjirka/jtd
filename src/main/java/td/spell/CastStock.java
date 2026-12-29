package td.spell;

import td.util.ThreadConfined;

import java.util.function.BooleanSupplier;

/**
 * The casts the player holds of a level's basic spell, whichever that is in the act in play: some as the level starts,
 * one more for each round won, up to a cap, kept in the save. While {@code endless} says so there is always one to
 * spend, and spending it leaves the stock as it is.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class CastStock {

    public static final int AT_START = 1;
    public static final int MOST = 2;

    private final BooleanSupplier endless;
    // A save between rounds reads it off the game loop.
    private volatile int held = AT_START;

    CastStock(BooleanSupplier endless) {
        this.endless = endless;
    }

    /** Whether there is a cast to spend. */
    boolean ready() {
        return this.held > 0 || this.endless.getAsBoolean();
    }

    /** Whether a cast kept back now would be wasted: no round won would add another. */
    boolean isFull() {
        return this.held >= MOST || this.endless.getAsBoolean();
    }

    /** One cast is spent. */
    void spend() {
        if (!this.endless.getAsBoolean()) {
            // The rule may be switched off from another thread between the check and here.
            this.held = Math.max(0, this.held - 1);
        }
    }

    /** A round won: one more cast, up to the cap. */
    void roundWon() {
        this.held = Math.min(MOST, this.held + 1);
    }

    /** Any thread: the casts held. */
    int held() {
        return this.held;
    }

    /** Puts back {@code saved} casts, at most the cap. */
    void restore(int saved) {
        this.held = Math.clamp(saved, 0, MOST);
    }
}
