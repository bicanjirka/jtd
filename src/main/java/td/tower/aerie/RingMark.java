package td.tower.aerie;

import td.path.Vec2;

/** An Aerie's ring of ice growing from {@code center}, cast on tick {@code castAt}, {@code pixelsPerTick} wider a tick. */
public record RingMark(Vec2 center, int castAt, float pixelsPerTick) {
}
