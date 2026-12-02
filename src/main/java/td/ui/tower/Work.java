package td.ui.tower;

import td.ui.being.Being;

import java.util.List;
import java.util.Optional;

/**
 * A tower's work in one {@link WorkPose}: the body that stands on its cell (its footing in it), the head it turns in
 * {@code headFacings} steps (built along {@code +x}), what stands in front of the head, its lamps, its anchors, and the
 * radius in cells its shadow spreads to. Each being is kept as pictures; the lamps are stamps over them.
 */
public record Work(Being body, Optional<Being> head, Optional<Being> front, List<Lamp> lamps, WorkAnchors anchors,
                   int headFacings, double footprint) {

    public Work {
        lamps = List.copyOf(lamps);
    }

    /** A work of a body alone. */
    public static Work of(Being body, WorkAnchors anchors, double footprint) {
        return new Work(body, Optional.empty(), Optional.empty(), List.of(), anchors, 1, footprint);
    }

    /** This work with {@code standing} as its body. */
    public Work withBody(Being standing) {
        return new Work(standing, this.head, this.front, this.lamps, this.anchors, this.headFacings, this.footprint);
    }

    /** This work with {@code turning} as its head, turned in {@code facings} steps. */
    public Work withHead(Being turning, int facings) {
        return new Work(this.body, Optional.of(turning), this.front, this.lamps, this.anchors, facings, this.footprint);
    }

    /** This work with {@code standing} in front of its head. */
    public Work withFront(Being standing) {
        return new Work(this.body, this.head, Optional.of(standing), this.lamps, this.anchors, this.headFacings,
                this.footprint);
    }

    /** This work with {@code lit} as its lamps. */
    public Work withLamps(List<Lamp> lit) {
        return new Work(this.body, this.head, this.front, lit, this.anchors, this.headFacings, this.footprint);
    }
}
