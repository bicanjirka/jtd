package td.tower.obelisk;

import td.util.ThreadConfined;

/**
 * At which of the latest ticks a stone held an enemy at full Toll, so that its light can grow and die down with them. A
 * tick it did not note counts as one without: a frozen stone's light dies down of itself.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class FullTollTicks {

    /** One short of the bits there are: a mask of them all would shift by nothing. */
    private static final int KEPT_TICKS = Long.SIZE - 1;

    /** A bit a tick, the lowest the tick noted last. */
    private long held;
    private int notedAt;

    void note(int gameTime, boolean full) {
        this.held = this.heldBy(gameTime) | (full ? 1 : 0);
        this.notedAt = gameTime;
    }

    /**
     * The share of the last {@code ticks} ticks to {@code gameTime} at which it held one; of all it keeps, when asked for
     * more.
     */
    float shareOf(int ticks, int gameTime) {
        int window = Math.min(ticks, KEPT_TICKS);
        return Long.bitCount(this.heldBy(gameTime) & (1L << window) - 1) / (float) window;
    }

    private long heldBy(int gameTime) {
        int since = gameTime - this.notedAt;
        return since < Long.SIZE ? this.held << since : 0;
    }
}
