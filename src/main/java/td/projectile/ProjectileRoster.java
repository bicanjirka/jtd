package td.projectile;

import td.enemy.EnemyMob;
import td.path.Vec2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Projectiles in flight. Towers add to it during a tick. */
public class ProjectileRoster implements ProjectileRegistry {

    private final List<Projectile> projectiles = new CopyOnWriteArrayList<>();

    @Override
    public List<Projectile> getProjectiles() {
        return Collections.unmodifiableList(this.projectiles);
    }

    public void add(Projectile projectile) {
        this.projectiles.add(projectile);
    }

    /**
     * Shoots {@code archer}'s arrow from {@code from} at {@code to}, {@code speed} pixels a tick; {@code landed} is told
     * where it came down, as it does, and tells whom it struck.
     */
    public void loose(int archer, Vec2 from, Vec2 to, float speed, Function<Vec2, Optional<EnemyMob>> landed) {
        this.add(new ArrowProjectile(archer, from, to, speed, landed));
    }

    /**
     * Advances every projectile, then removes the finished ones; the list's iterator cannot remove.
     */
    public void doTick(int gameTime) {
        List<Projectile> finished = new ArrayList<>();
        for (Projectile projectile : this.projectiles) {
            projectile.doTick(gameTime);
            if (projectile.isFinished()) {
                finished.add(projectile);
            }
        }
        this.projectiles.removeAll(finished);
    }

    public void clear() {
        this.projectiles.clear();
    }
}
