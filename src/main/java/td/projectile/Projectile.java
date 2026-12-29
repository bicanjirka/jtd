package td.projectile;

/**
 * One shell, missile or arrow in flight, as the roster ticks it and drops it. Where one is and how it looks are
 * read from its concrete type, by an exhaustive {@code switch}.
 */
public sealed interface Projectile permits ArrowProjectile, CannonballProjectile, MissileProjectile {

    void doTick(int gameTime);

    /** True once resolved, so the roster drops it. */
    boolean isFinished();
}
