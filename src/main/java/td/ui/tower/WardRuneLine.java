package td.ui.tower;

import td.ui.render.ZoneArcDraw;
import td.ui.render.ZoneDraw;
import td.util.ThreadConfined;

import java.util.List;

/**
 * The line round a board's wards: the stretches of their rims that no other ward covers. The wards stand from frame to
 * frame, and tracing them cost more than the rest of a frame's build, so the line is traced when they change and kept
 * while they stand as they did.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WardRuneLine {

    private List<ZoneDraw> wards = List.of();
    private List<ZoneArcDraw> arcs = List.of();

    /** The line round {@code wards}. */
    List<ZoneArcDraw> round(List<ZoneDraw> wards) {
        if (!wards.equals(this.wards)) {
            List<ZoneDraw> standing = List.copyOf(wards);
            this.arcs = List.copyOf(ZoneOutlineTracer.trace(standing));
            this.wards = standing;
        }
        return this.arcs;
    }
}
