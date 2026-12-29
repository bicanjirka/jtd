package td.projectile;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.Optional;
import java.util.function.Function;

/**
 * An arrow shot in an arc at a point: it never turns after whom it was shot at, and hurts where it comes down. There it
 * sticks a moment, in the ground or in whom it struck, and does nothing more.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ArrowProjectile implements Projectile {

    /** How long it sticks where it came down. */
    public static final int STICKS_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2);

    private final Flight flight;
    private final int archer;
    private final Vec2 from;
    private final Vec2 to;
    private final float speed;
    private final Function<Vec2, Optional<EnemyMob>> landed;
    private Optional<EnemyMob> struck = Optional.empty();
    private int stuckTicks = -1;

    /**
     * @param archer whose it is of those on one building, counted from 0
     * @param speed  over the ground, in pixels a tick
     * @param landed told where it comes down, as it does; it tells whom it struck
     */
    public ArrowProjectile(int archer, Vec2 from, Vec2 to, float speed, Function<Vec2, Optional<EnemyMob>> landed) {
        this.flight = new Flight(from.x(), from.y());
        this.archer = archer;
        this.from = from;
        this.to = to;
        this.speed = speed;
        this.landed = landed;
    }

    @Override
    public void doTick(int gameTime) {
        if (!this.flight.startTick()) {
            return;
        }
        if (this.stuckTicks >= 0) {
            this.stuckTicks++;
            if (this.stuckTicks >= STICKS_TICKS) {
                this.flight.finish();
            }
        } else if (this.flight.stepTo(this.to.x(), this.to.y(), this.speed)) {
            this.struck = this.landed.apply(this.to);
            this.stuckTicks = 0;
        }
    }

    @Override
    public boolean isFinished() {
        return this.flight.finished();
    }

    /** Whose it is of the archers on one building, counted from 0. */
    public int archer() {
        return this.archer;
    }

    /** Where it was shot from, on the ground. */
    public Vec2 from() {
        return this.from;
    }

    /** Where it comes down. */
    public Vec2 to() {
        return this.to;
    }

    /** The enemy it came down on. */
    public Optional<EnemyMob> struck() {
        return this.struck;
    }

    /** How many ticks it has stuck where it came down; negative while it flies. */
    public int stuckTicks() {
        return this.stuckTicks;
    }

    /** How much of its way it has flown, 0 to 1, {@code interpolationAlpha} of the way from the last tick to this one. */
    public double flown(double interpolationAlpha) {
        double x = this.flight.prevX() + (this.flight.x() - this.flight.prevX()) * interpolationAlpha;
        double y = this.flight.prevY() + (this.flight.y() - this.flight.prevY()) * interpolationAlpha;
        double way = Math.hypot(this.to.x() - this.from.x(), this.to.y() - this.from.y());
        return way > 0 ? Math.min(1, Math.hypot(x - this.from.x(), y - this.from.y()) / way) : 1;
    }
}
