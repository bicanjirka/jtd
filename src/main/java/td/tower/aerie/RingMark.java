package td.tower.aerie;

import td.path.Vec2;

/**
 * An Aerie's ring of ice growing from {@code center}, cast on tick {@code castAt}, {@code pixelsPerTick} wider a tick,
 * gone once it is {@code reach} pixels out, past every place on the board.
 */
public record RingMark(Vec2 center, int castAt, float pixelsPerTick, float reach) {
}
