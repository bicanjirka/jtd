package td.ui.render;

/**
 * A missile in flight, position already interpolated; {@code facingRadians} is its direction of travel, {@code length}
 * how long it is drawn, in pixels, and {@code trail} what it leaves behind it.
 */
public record MissileDraw(LoadedMissile kind, float x, float y, double facingRadians, float length, FlightTrail trail)
        implements ProjectileDraw {
}
