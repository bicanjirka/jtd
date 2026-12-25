package td.projectile;

import java.util.Optional;

/**
 * Flies straight to the point it was aimed at and never re-aims, so a fast enemy can dodge it.
 * Detonates there whether or not anything is left to hit. It is lobbed: its position is where it is
 * over the ground, which moves at one speed; how high it is drawn is the view's.
 */
public final class CannonballProjectile implements Projectile {

    private final Flight flight;
    private final double startX;
    private final double startY;
    private final double destinationX;
    private final double destinationY;
    private final ProjectileStats stats;
    private final ShellLook look;
    private final Optional<ShellLook> carried;
    private final ShellLaunch launch;
    private final PointImpact impact;

    public CannonballProjectile(double startX, double startY, double destinationX, double destinationY,
                                float speed, PointImpact impact) {
        this(startX, startY, destinationX, destinationY, ProjectileStats.of(speed), ShellLook.NORMAL, impact);
    }

    public CannonballProjectile(double startX, double startY, double destinationX, double destinationY,
                                ProjectileStats stats, ShellLook look, PointImpact impact) {
        this(startX, startY, destinationX, destinationY, stats, look, Optional.empty(), ShellLaunch.barrel(0), impact);
    }

    /**
     * A shell of {@code look} that starts as {@code launch} says and also carries a share of a {@code carried} payload,
     * drawn as that payload's tail.
     */
    public CannonballProjectile(double startX, double startY, double destinationX, double destinationY,
                                ProjectileStats stats, ShellLook look, Optional<ShellLook> carried,
                                ShellLaunch launch, PointImpact impact) {
        this.flight = new Flight(startX, startY);
        this.startX = startX;
        this.startY = startY;
        this.destinationX = destinationX;
        this.destinationY = destinationY;
        this.stats = stats;
        this.look = look;
        this.carried = carried;
        this.launch = launch;
        this.impact = impact;
    }

    public ProjectileStats stats() {
        return this.stats;
    }

    /** What this shell carries. */
    public ShellLook look() {
        return this.look;
    }

    /** The payload it carries a share of besides its own kind, if any. */
    public Optional<ShellLook> carried() {
        return this.carried;
    }

    /** Where it starts, out of a barrel or from above: only its drawing tells. */
    public ShellLaunch launch() {
        return this.launch;
    }

    /** Where it was fired from, on the ground: its tower's centre, or where the plane that let it go flew over. */
    public double startX() {
        return this.startX;
    }

    public double startY() {
        return this.startY;
    }

    public double destinationX() {
        return this.destinationX;
    }

    public double destinationY() {
        return this.destinationY;
    }

    /** How far it flies over the ground, from the muzzle to where it lands, in pixels. */
    public double distance() {
        return Math.hypot(this.destinationX - this.startX, this.destinationY - this.startY);
    }

    /** How many ticks from now it lands. */
    public int ticksToLanding() {
        double left = Math.hypot(this.destinationX - this.flight.x(), this.destinationY - this.flight.y());
        return Math.max(1, (int) Math.ceil(left / this.stats.speed()));
    }

    /** How far it has flown from the muzzle when over {@code x, y}, in pixels. */
    public double flownAt(double x, double y) {
        return Math.hypot(x - this.startX, y - this.startY);
    }

    @Override
    public void doTick(int gameTime) {
        if (this.flight.startTick()) {
            this.advance(gameTime);
        }
    }

    private void advance(int gameTime) {
        double dx = this.destinationX - this.flight.x();
        double dy = this.destinationY - this.flight.y();
        double distance = Math.hypot(dx, dy);
        float speed = this.stats.speed();
        if (distance <= speed) {
            this.flight.moveTo(this.destinationX, this.destinationY);
            this.impact.onImpact(this.destinationX, this.destinationY, gameTime);
            this.flight.finish();
        } else {
            this.flight.moveBy(dx / distance * speed, dy / distance * speed);
        }
    }

    @Override
    public boolean isFinished() {
        return this.flight.finished();
    }

    public double getX() {
        return this.flight.x();
    }

    public double getY() {
        return this.flight.y();
    }

    /** Position as of the previous tick, the interpolation source. */
    public double getPrevX() {
        return this.flight.prevX();
    }

    public double getPrevY() {
        return this.flight.prevY();
    }
}
