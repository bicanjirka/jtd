package td.tower.obelisk;

import td.path.Vec2;
import td.tower.MomentMemory;

import java.util.OptionalInt;

/**
 * Where the Sundial's shadow struck an enemy, for the flash the board draws there: how many times its plain hit it
 * dealt ({@code factor}, above 1 where a field deepens it), and the tick it struck.
 */
public record ShadowHit(Vec2 at, float factor, int atTick) {

    /** The ticks since it struck, while they are within {@code window}. */
    public OptionalInt ticksSince(int gameTime, int window) {
        return MomentMemory.ticksSince(OptionalInt.of(this.atTick), gameTime, window);
    }
}
