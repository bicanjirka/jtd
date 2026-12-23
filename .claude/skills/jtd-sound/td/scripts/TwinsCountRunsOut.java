package td.scripts;

import td.PlayedTwins;
import td.util.TickSpeed;

/**
 * The count runs out: all of its pulses, the rebirth, then a fall that takes its voice from the music and no more, and the
 * other's, which ends the fight.
 */
public final class TwinsCountRunsOut extends PlayedTwins {

    public TwinsCountRunsOut() {
        super(TickSpeed.NORMAL, 46);
        this.send(2.5);
        this.lightningFalls(18);
        this.thunderFalls(33);
        this.lightningFalls(36);
    }
}
