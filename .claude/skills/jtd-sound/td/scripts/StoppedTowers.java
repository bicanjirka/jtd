package td.scripts;

import td.PlayedStops;
import td.util.TickSpeed;

/** Towers along the road at the normal speed, as jammers walk past them and a blinding field is left among them until the wave ends. */
public final class StoppedTowers extends PlayedStops {

    public StoppedTowers() {
        super(TickSpeed.NORMAL);
    }
}
