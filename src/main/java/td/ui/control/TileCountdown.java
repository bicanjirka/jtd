package td.ui.control;

import java.util.OptionalInt;

/**
 * What a tile shows while what it offers waits out a cooldown, in place of a tag: the time left over its picture, and a
 * bar under it that fills toward ready.
 *
 * @param seconds the time left, in whole seconds; empty for no digits
 * @param share   how full the bar is, 0 to 1
 */
public record TileCountdown(OptionalInt seconds, float share) {
}
