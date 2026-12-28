package td.ui.place;

import td.ui.render.PlaceDraw;
import td.util.ThreadConfined;

/**
 * Adds up the wind that has turned the sails on a place: it blows as strongly as the place lives, while people live there. Kept
 * from frame to frame (ADR 0063): sails that slow down where a send finds them have no heading a frame could work out.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class WindClock {

    private double blown;
    private double lastSeconds;

    /** {@code place}, the one the next frame shows, with the wind up to then. */
    public PlaceDraw blowOn(PlaceDraw place) {
        if (!HiveMap.swarms(place.stage())) {
            this.blown += place.life() * Math.max(0, place.seconds() - this.lastSeconds);
        }
        this.lastSeconds = place.seconds();
        return place.withBlown(this.blown);
    }
}
