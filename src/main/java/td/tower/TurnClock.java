package td.tower;

import td.util.ThreadConfined;

/**
 * The tick of a tower's latest turn, for what its turn reaches. A projectile lands before the towers act, so what it
 * calls back is passed its own tick and never reads this one.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class TurnClock {

    private int now;

    public int now() {
        return this.now;
    }

    void start(int gameTime) {
        this.now = gameTime;
    }
}
