package td.projectile;

import td.path.Vec2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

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

    /** Shoots an arrow from {@code from} at {@code to}, {@code speed} pixels a tick; {@code landed} is told where it came down, as it does. */
    public void loose(Vec2 from, Vec2 to, float speed, Consumer<Vec2> landed) {
        this.add(new ArrowProjectile(from, to, speed, (x, y, _) -> landed.accept(new Vec2(x, y))));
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
