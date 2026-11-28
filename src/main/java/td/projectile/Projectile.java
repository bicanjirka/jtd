package td.projectile;

/**
 * One shell or missile in flight, as the roster ticks it and drops it. Concrete types, and so where one is, are
 * reached only through {@link ProjectileVisitor}.
 */
public interface Projectile {

    void doTick(int gameTime);

    <R> R accept(ProjectileVisitor<R> visitor);

    /** True once resolved, so the roster drops it. */
    boolean isFinished();
}
