package td.enemy;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.path.Vec2;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;

/** What an arrow of the player's, shot by no tower, does where it comes down. */
public final class ArrowWounds {

    private ArrowWounds() {
    }

    /**
     * An arrow comes down at {@code at}: it strikes the enemy nearest there within {@code reach} pixels, hidden or not,
     * for {@code points} of physical damage, unless that one dodges. Nobody is credited with it. Whom it came down on.
     */
    public static Optional<EnemyMob> land(EnemyRegistry enemies, Vec2 at, double reach, float points) {
        Optional<EnemyMob> struck = Arrays.stream(enemies.getEnemies()).filter(enemy -> enemy.validTarget() && distance(enemy, at) <= reach)
                .min(Comparator.comparingDouble(enemy -> distance(enemy, at)));
        struck.ifPresent(enemy -> enemy.takeHit(Damage.physical(DamageUnits.ofPoints(points)), AttackProfile.none().asAimed()));
        return struck;
    }

    private static double distance(EnemyMob enemy, Vec2 at) {
        return Math.hypot(enemy.getX() - at.x(), enemy.getY() - at.y());
    }
}
