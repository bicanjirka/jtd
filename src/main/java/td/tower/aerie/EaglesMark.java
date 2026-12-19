package td.tower.aerie;

import td.path.Vec2;

/**
 * Where an Aerie's eagles are, for the board: on their way from {@code from} on tick {@code leftAt} to {@code to} on
 * tick {@code arrivesAt}, or, the two the same, over the enemy they carry.
 */
public record EaglesMark(Vec2 from, Vec2 to, int leftAt, int arrivesAt) {
}
