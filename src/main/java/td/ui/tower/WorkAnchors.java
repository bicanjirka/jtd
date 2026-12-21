package td.ui.tower;

import td.ui.being.BeingPoint;

import java.util.List;

/**
 * Where a work has the points its transients start from, in cells, with its head along {@code +x}: how high its top
 * stands, how far out and how high a shot leaves it, how far a shot slides its head back, how high the head turns, and
 * where birds sit on it, in order.
 */
public record WorkAnchors(double top, double muzzle, double muzzleHeight, double recoilSlide, double pivotHeight,
                          List<BeingPoint> perches) {

    public WorkAnchors {
        perches = List.copyOf(perches);
    }

    /** A work with no head: what leaves it leaves its top. */
    public static WorkAnchors topped(double top) {
        return new WorkAnchors(top, 0, top, 0, top, List.of());
    }

    /** This work with a head that turns at {@code pivot} and shoots from {@code along} out, {@code high} up. */
    public WorkAnchors withMuzzle(double along, double high, double pivot) {
        return new WorkAnchors(this.top, along, high, this.recoilSlide, pivot, this.perches);
    }

    /** This work with a head a shot slides back {@code slide}. */
    public WorkAnchors withRecoil(double slide) {
        return new WorkAnchors(this.top, this.muzzle, this.muzzleHeight, slide, this.pivotHeight, this.perches);
    }

    /** This work with birds sitting at {@code at}, in order. */
    public WorkAnchors withPerches(List<BeingPoint> at) {
        return new WorkAnchors(this.top, this.muzzle, this.muzzleHeight, this.recoilSlide, this.pivotHeight, at);
    }
}
