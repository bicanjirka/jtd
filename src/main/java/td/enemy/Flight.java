package td.enemy;

import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Vec2;
import td.zone.ZoneKind;

import java.util.Optional;

/**
 * A straight cut of its lane one mob flies, which its course takes in place of the lane between where it took off and
 * where it lands, so how far it has to go stays defined all the way.
 *
 * @param course  what it walks meanwhile: its lane with the cut in it
 * @param from    where it took off, along its course and its lane alike
 * @param to      where it lands, along its lane
 * @param landing where it lands, along its course as it flies
 * @param near    where it took off, in board pixels
 */
record Flight(ArcLengthPath course, double from, double to, double landing, Vec2 near) {

    /** What one in flight floats over. */
    private static final GroundTrait OVER = GroundTrait.airborne();

    /** Between two places along {@code lane} as it runs now; empty unless it leads on over a part of it, short of both its ends. */
    static Optional<Flight> over(Lane lane, double from, double to) {
        return lane.cut(from, to).map(cut -> new Flight(cut.course(), from, to, from + cut.step(), cut.near()));
    }

    /** {@code distance} further from {@code along} its course, or as much of that as brings it to where it lands. */
    double held(double along, double distance) {
        return Math.max(0.0, Math.min(this.landing - along, distance));
    }

    /** Whether it lands {@code along} its course. */
    boolean landsAt(double along) {
        return along >= this.landing;
    }

    /** Where along its lane a place {@code along} its course is: on the cut, as far through it. */
    double onLane(double along) {
        if (along <= this.from) {
            return along;
        }
        if (along >= this.landing) {
            return along - this.landing + this.to;
        }
        return this.from + (along - this.from) / (this.landing - this.from) * (this.to - this.from);
    }

    /** How far a ground zone of {@code kind} reaches it, {@code own} by its traits: no more than one Airborne. */
    static GroundReach groundReach(ZoneKind kind, GroundReach own) {
        GroundReach flying = OVER.groundReach(kind);
        return flying.compareTo(own) > 0 ? flying : own;
    }
}
