package td.scripts;

import td.PlayedTwins;
import td.util.TickSpeed;

/**
 * The twins fall close together: the intro plays to its end, the Lightning falls in the fight, the count begins, and the
 * Thunder falls while it runs. The level is won with that, so the fight's end rings out under the victory.
 */
public final class TwinsFallInTime extends PlayedTwins {

    public TwinsFallInTime() {
        super(TickSpeed.NORMAL, 38);
        this.send(2.5);
        this.lightningFalls(17);
        this.thunderFalls(24);
    }
}
