package td.tower.sniper;

import td.path.Vec2;

/**
 * A line a shot struck everyone along, for drawing.
 *
 * @param from  where it starts, in pixels
 * @param to    where it ends, in pixels
 * @param width how near the line an enemy was struck, in pixels
 * @param tick  the tick it struck
 */
public record StruckLine(Vec2 from, Vec2 to, double width, int tick) {
}
