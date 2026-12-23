package td.scripts;

import td.PlayedStops;
import td.util.TickSpeed;

/** Towers along the road at super fast, as jammers walk past them and a blinding field is left among them until the wave ends. */
public final class StoppedAtSuperFast extends PlayedStops {

    public StoppedAtSuperFast() {
        super(TickSpeed.SUPER_FAST);
    }
}
