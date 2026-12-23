package td.scripts;

import td.PlayedTwins;
import td.util.TickSpeed;

/** The count runs out at super fast, in less time than its pulses need: none of them comes after the rebirth. */
public final class TwinsAtSuperFast extends PlayedTwins {

    public TwinsAtSuperFast() {
        super(TickSpeed.SUPER_FAST, 16);
        this.send(1);
        this.lightningFalls(1.5);
        this.thunderFalls(4.8);
        this.lightningFalls(5.1);
    }
}
