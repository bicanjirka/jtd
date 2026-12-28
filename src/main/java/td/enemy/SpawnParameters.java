package td.enemy;

import td.path.Vec2;

import java.util.Optional;
import java.util.OptionalLong;

/**
 * A mob's birth parameters: spawn delay in ticks, health, bounty, size and speed multipliers,
 * formation offset, path index, what a kill of it pays in credits, whether its health is final or
 * still to be scaled as any mob's is, for one that another broke into its birth, for one that another called the
 * caller's id, and its place in its wave's line. {@link #atSlot(double, float, int, int)} is the plain form.
 * <p>
 * {@code localOffset} is relative to the spawn-point facing: {@code x} forward, {@code y} lateral.
 */
public record SpawnParameters(int delayTicks, int health, int price, float sizeMultiplier, float speedMultiplier,
                               Vec2 localOffset, int pathIndex, KillPay pay,
                               boolean healthIsFinal, Optional<SplitBirth> split, OptionalLong caller, LinePlace line) {

    /**
     * Ticks one slot of spacing is worth to an enemy of speed 1, unless a wave says otherwise: a slot is a distance,
     * so a slower enemy takes longer to walk it.
     */
    public static final float DEFAULT_DELAY_TICKS_PER_SLOT = 22.4f;

    /** No multipliers or offset, on path 0. */
    public static SpawnParameters atSlot(double slotPosition, float baseSpeed, int health, int price) {
        return atSlot(slotPosition, baseSpeed, health, price, 0);
    }

    /** No multipliers or offset, on the given path. */
    public static SpawnParameters atSlot(double slotPosition, float baseSpeed, int health, int price, int pathIndex) {
        return of(slotPosition, baseSpeed, health, price, 1f, 1f, new Vec2(0, 0), pathIndex);
    }

    /** On path 0. */
    public static SpawnParameters of(double slotPosition, float baseSpeed, int health, int price,
                                      float sizeMultiplier, float speedMultiplier, Vec2 localOffset) {
        return of(slotPosition, baseSpeed, health, price, sizeMultiplier, speedMultiplier, localOffset, 0);
    }

    public static SpawnParameters of(double slotPosition, float baseSpeed, int health, int price,
                                      float sizeMultiplier, float speedMultiplier, Vec2 localOffset, int pathIndex) {
        float speed = baseSpeed * speedMultiplier;
        // Guarded rather than dividing by a zero speed, which would round to Integer.MAX_VALUE.
        double delayTicks = speed <= 0 ? 0 : DEFAULT_DELAY_TICKS_PER_SLOT * slotPosition / speed;
        return afterTicks(delayTicks, health, price, sizeMultiplier, speedMultiplier, localOffset, pathIndex);
    }

    /**
     * Spawning {@code delayTicks} ticks after its wave starts, rounded to whole ticks; none if that is not positive.
     */
    public static SpawnParameters afterTicks(double delayTicks, int health, int price, float sizeMultiplier,
                                             float speedMultiplier, Vec2 localOffset, int pathIndex) {
        int ticks = delayTicks <= 0 ? 0 : (int) Math.round(delayTicks);
        return new SpawnParameters(ticks, health, price, sizeMultiplier, speedMultiplier, localOffset, pathIndex,
                KillPay.price(), false, Optional.empty(), OptionalLong.empty(), LinePlace.none());
    }

    /** A kill of it paying {@code pay}. */
    public SpawnParameters withPay(KillPay pay) {
        return new SpawnParameters(this.delayTicks, this.health, this.price, this.sizeMultiplier, this.speedMultiplier,
                this.localOffset, this.pathIndex, pay, this.healthIsFinal, this.split, this.caller, this.line);
    }

    /** Sent at {@code line}'s place of its wave. */
    public SpawnParameters withLine(LinePlace line) {
        return new SpawnParameters(this.delayTicks, this.health, this.price, this.sizeMultiplier, this.speedMultiplier,
                this.localOffset, this.pathIndex, this.pay, this.healthIsFinal, this.split, this.caller, line);
    }

    /** The points of health one of {@code definition} is born with, enemies' health scaled by {@code scale}: one at least. */
    int healthPoints(EnemyDefinition definition, float scale) {
        // Divided after the spawn shape's multiplier, which the wave already applied to the health.
        // A share of another mob's health was scaled with that.
        return this.healthIsFinal ? this.health
                : Math.max(1, Math.round(this.health / definition.healthDivisor() * scale));
    }

    /** Born with {@code points} of health exactly. */
    SpawnParameters withFinalHealth(int points) {
        return new SpawnParameters(this.delayTicks, points, this.price, this.sizeMultiplier, this.speedMultiplier,
                this.localOffset, this.pathIndex, this.pay, true, this.split, this.caller, this.line);
    }

    /**
     * The same birth again, at once and unpaid as whatever it brought is, with {@code points} of health exactly, called by
     * the mob {@code caller}.
     */
    SpawnParameters rising(long caller, int points) {
        return new SpawnParameters(0, points, 0, this.sizeMultiplier, this.speedMultiplier, this.localOffset, this.pathIndex,
                this.pay.ofBrought(), true, Optional.empty(), OptionalLong.of(caller), this.line);
    }

    /** Called by the mob {@code id}. */
    SpawnParameters calledBy(long id) {
        return this.withCaller(OptionalLong.of(id));
    }

    /** Called by the mob {@code caller}, or by none. */
    SpawnParameters withCaller(OptionalLong caller) {
        return new SpawnParameters(this.delayTicks, this.health, this.price, this.sizeMultiplier, this.speedMultiplier,
                this.localOffset, this.pathIndex, this.pay, this.healthIsFinal, this.split, caller, this.line);
    }

    /** A body {@code sizeMultiplier} big that {@code birth}'s parent broke into, on path {@code pathIndex}. */
    static SpawnParameters splitOff(SplitBirth birth, float sizeMultiplier, int pathIndex) {
        return new SpawnParameters(0, birth.health(), 0, sizeMultiplier, 1f, new Vec2(0, 0), pathIndex,
                birth.parent().life().fight().pay(), true, Optional.of(birth), OptionalLong.empty(), LinePlace.none());
    }
}
