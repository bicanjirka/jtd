package td.tower;

import td.path.Vec2;

import java.util.OptionalInt;

/** A tower's spell as it was cast, for the presentation: where it came onto the board, and on which tick. */
public record CastMark(Vec2 at, int tick) {

    /** Whether it was cast within the {@code window} of ticks up to {@code gameTime}. */
    public boolean isWithin(int gameTime, int window) {
        return MomentMemory.ticksSince(OptionalInt.of(this.tick), gameTime, window).isPresent();
    }
}
