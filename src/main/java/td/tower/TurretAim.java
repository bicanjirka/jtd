package td.tower;

import td.path.Bearing;
import td.util.ThreadConfined;

/**
 * Turns toward a desired heading at a capped angular speed, always the shorter way; a turret attacks only where it has
 * turned to. {@link #tick(double)} advances one step;
 * {@link #radiansAt(double)} interpolates for rendering.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class TurretAim {

    /** A heading this near to another counts as it. */
    private static final double ALIGNED_RADIANS = 0.05;

    private final double maxTurnRadiansPerTick;
    /** Where it faces with nothing to aim at between waves, and faces as each wave starts. */
    private final double restRadians;
    private double previousRadians;
    private double currentRadians;

    /** Facing {@code restRadians}, its rest pose. */
    public TurretAim(double maxTurnRadiansPerTick, double restRadians) {
        if (maxTurnRadiansPerTick <= 0) {
            throw new IllegalArgumentException("maxTurnRadiansPerTick must be positive: " + maxTurnRadiansPerTick);
        }
        this.maxTurnRadiansPerTick = maxTurnRadiansPerTick;
        this.restRadians = restRadians;
        this.previousRadians = restRadians;
        this.currentRadians = restRadians;
    }

    private static double clamp(double value, double bound) {
        return Math.max(-bound, Math.min(bound, value));
    }

    /**
     * Turns at most {@code maxTurnRadiansPerTick} toward {@code desiredRadians}, the shorter way.
     */
    public void tick(double desiredRadians) {
        this.previousRadians = this.currentRadians;
        double step = clamp(Bearing.normalized(desiredRadians - this.currentRadians), this.maxTurnRadiansPerTick);
        this.currentRadians = this.currentRadians + step;
    }

    /** One tick with nowhere to turn: it stays as it faces. */
    public void hold() {
        this.previousRadians = this.currentRadians;
    }

    /** Whether it faces {@code radians} now. */
    public boolean faces(double radians) {
        return Math.abs(Bearing.normalized(radians - this.currentRadians)) <= ALIGNED_RADIANS;
    }

    /** One step toward the rest pose, as {@link #tick(double)} turns toward a target. */
    public void settle() {
        this.tick(this.restRadians);
    }

    /** Faces the rest pose at once. */
    public void rest() {
        this.previousRadians = this.restRadians;
        this.currentRadians = this.restRadians;
    }

    /** The heading between the last two ticks, blended the shorter way around. */
    public double radiansAt(double interpolationAlpha) {
        double diff = Bearing.normalized(this.currentRadians - this.previousRadians);
        return this.previousRadians + diff * interpolationAlpha;
    }

    /** The heading after the last tick, unwrapped: it accumulates every turn taken. */
    public double currentRadians() {
        return this.currentRadians;
    }
}
