package td.ui.render;

import java.util.List;

/**
 * What a shot has laid behind it along its way, measured in the length of a whole tail: {@code points} from its head
 * back, {@code reach} how much of a tail it shows now, and {@code laid} all it ever laid, so that what lies in the
 * tail stays where it was laid while the head flies on. {@code seed} tells one shot's tail from another's.
 */
public record FlightTrail(List<Point> points, double laid, double reach, int seed) {

    /** A point on screen the shot passed, {@code age} back: 0 at its head, 1 at the end of a whole tail. */
    public record Point(double x, double y, double age) {
    }
}
