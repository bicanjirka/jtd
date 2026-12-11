package td.wave;

import td.path.Point;

/** A wall on a lane that may come down in play, as two cells of the lane: the one before it, and the one beyond. */
public record ShortcutDefinition(Point from, Point to) {
}
