package td.tower.mortar;

import td.path.Vec2;

/**
 * An Air Strike's plane as a frame draws it: where it was a tick ago and where it is now, in board pixels, and its
 * heading in radians.
 */
public record PlaneMark(Vec2 from, Vec2 at, double heading) {
}
