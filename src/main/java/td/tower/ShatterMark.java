package td.tower;

import td.effect.IceKind;
import td.path.Vec2;

/** Where a freeze's ice just burst, for the shards the board throws out over {@code radius}: of {@code ice}. */
public record ShatterMark(Vec2 at, float radius, int startedAtTick, IceKind ice) {
}
