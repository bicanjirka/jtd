package td.scripts;

import td.PlayedTwins;
import td.util.TickSpeed;

/**
 * The Lightning falls within the intro, which that cuts, and a silence on the Thunder holds the count for some seconds:
 * the pulse it stands at comes once, and the others after it.
 */
public final class TwinsCountIsHeld extends PlayedTwins {

    public TwinsCountIsHeld() {
        super(TickSpeed.NORMAL, 32);
        this.send(2.5);
        this.lightningFalls(7);
        this.thunderIsSilenced(12.2, 4);
    }
}
