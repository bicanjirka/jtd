package td.projectile;

import td.path.Vec2;

/** An arrow shot in an arc at a point: it never turns after whom it was shot at, and hurts where it comes down. */
public final class ArrowProjectile implements Projectile {

    private final Flight flight;
    private final Vec2 from;
    private final Vec2 to;
    private final float speed;
    private final PointImpact impact;

    /** @param speed over the ground, in pixels a tick */
    public ArrowProjectile(Vec2 from, Vec2 to, float speed, PointImpact impact) {
        this.flight = new Flight(from.x(), from.y());
        this.from = from;
        this.to = to;
        this.speed = speed;
        this.impact = impact;
    }

    @Override
    public void doTick(int gameTime) {
        if (this.flight.startTick() && this.flight.stepTo(this.to.x(), this.to.y(), this.speed)) {
            this.impact.onImpact(this.to.x(), this.to.y(), gameTime);
            this.flight.finish();
        }
    }

    @Override
    public boolean isFinished() {
        return this.flight.finished();
    }

    /** Where it was shot from, on the ground. */
    public Vec2 from() {
        return this.from;
    }

    /** Where it comes down. */
    public Vec2 to() {
        return this.to;
    }

    /** How much of its way it has flown, 0 to 1, {@code interpolationAlpha} of the way from the last tick to this one. */
    public double flown(double interpolationAlpha) {
        double x = this.flight.prevX() + (this.flight.x() - this.flight.prevX()) * interpolationAlpha;
        double y = this.flight.prevY() + (this.flight.y() - this.flight.prevY()) * interpolationAlpha;
        double way = Math.hypot(this.to.x() - this.from.x(), this.to.y() - this.from.y());
        return way > 0 ? Math.min(1, Math.hypot(x - this.from.x(), y - this.from.y()) / way) : 1;
    }
}
