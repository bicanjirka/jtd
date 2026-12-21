package td.tower.obelisk;

import td.path.Vec2;

import java.util.OptionalInt;

/**
 * A Menhir as a frame draws it: where it stands in board pixels, how worn it is as a share of its strength, the tick it
 * fell, and the tick it ended, none while it stands.
 */
public record MenhirMark(Vec2 at, float worn, int fellAt, OptionalInt ended) {
}
