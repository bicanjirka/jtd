package td.enemy;

import td.util.ThreadConfined;

/** The tick a turn of time last landed on and the mob that turned it: nothing else is cast or born on that tick. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class TurnOfTimeMark {

    private int at = -1;
    private long by;

    /** The mob {@code by} turned time back on tick {@code gameTime}. */
    void mark(long by, int gameTime) {
        this.at = gameTime;
        this.by = by;
    }

    /** Forgets it, as a new round or a cleared board does, whose ticks may count from anew. */
    void clear() {
        this.at = -1;
    }

    /** Whether time was turned back on tick {@code gameTime}. */
    boolean isOn(int gameTime) {
        return this.at == gameTime;
    }

    /** Whether time was turned back on tick {@code gameTime} by another than the mob {@code self}. */
    boolean holdsBack(long self, int gameTime) {
        return this.isOn(gameTime) && this.by != self;
    }
}
