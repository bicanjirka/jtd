package td.tower.obelisk;

import td.util.ThreadConfined;

/**
 * At which of the latest ticks a stone held an enemy at full Toll, so that its light can grow and die down with them. A
 * tick it did not note counts as one without: a frozen stone's light dies down of itself.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class FullTollTicks {

    /** A bit a tick, the lowest the tick noted last. */
    private long held;
    private int notedAt;

    void note(int gameTime, boolean full) {
        this.held = this.heldBy(gameTime) | (full ? 1 : 0);
        this.notedAt = gameTime;
    }

    /** The share of the last {@code ticks} ticks to {@code gameTime} at which it held one; {@code ticks} under 64. */
    float shareOf(int ticks, int gameTime) {
        return Long.bitCount(this.heldBy(gameTime) & (1L << ticks) - 1) / (float) ticks;
    }

    private long heldBy(int gameTime) {
        int since = gameTime - this.notedAt;
        return since < Long.SIZE ? this.held << since : 0;
    }
}
