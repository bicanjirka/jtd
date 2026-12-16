package td.tower.targeting;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.EnemyTarget;
import td.path.Vec2;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Enemies within a radius of a point: {@link #visible} for what a tower may aim at, {@link
 * #everyone} for what an area effect touches, hidden enemies included.
 */
public final class InRangeTargetQuery implements TargetQuery {

    private final double x;
    private final double y;
    private final float range;
    private final Predicate<EnemyMob> isLegal;

    private InRangeTargetQuery(double x, double y, float range, Predicate<EnemyMob> isLegal) {
        this.x = x;
        this.y = y;
        this.range = range;
        this.isLegal = isLegal;
    }

    public static InRangeTargetQuery everyone(double x, double y, float range) {
        return new InRangeTargetQuery(x, y, range, EnemyMob::validTarget);
    }

    public static InRangeTargetQuery visible(double x, double y, float range) {
        return new InRangeTargetQuery(x, y, range, EnemyMob::canBeTargeted);
    }

    public static InRangeTargetQuery everyone(Vec2 at, float range) {
        return everyone(at.x(), at.y(), range);
    }

    public static InRangeTargetQuery visible(Vec2 at, float range) {
        return visible(at.x(), at.y(), range);
    }

    /** {@link #everyone(Vec2, float)} around where {@code center} stands, but {@code center} itself. */
    public static InRangeTargetQuery around(EnemyTarget center, float range) {
        Vec2 at = center.position();
        return new InRangeTargetQuery(at.x(), at.y(), range, enemy -> enemy != center && enemy.validTarget());
    }

    /** Whether any enemy in {@code enemyRegistry} matches, without listing them. */
    public boolean anyIn(EnemyRegistry enemyRegistry) {
        float range2 = this.range * this.range;
        for (EnemyMob e : enemyRegistry.getEnemies()) {
            if (this.matches(e, range2)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<EnemyMob> matching(EnemyRegistry enemyRegistry) {
        float range2 = this.range * this.range;
        List<EnemyMob> matches = new ArrayList<>();
        for (EnemyMob e : enemyRegistry.getEnemies()) {
            if (this.matches(e, range2)) {
                matches.add(e);
            }
        }
        return matches;
    }

    /** Where it stands first: whether it is hidden may have to resolve its whole stat sheet, and most stand out of range. */
    private boolean matches(EnemyMob e, float range2) {
        return WithinRange.of(e, this.x, this.y, range2) && this.isLegal.test(e);
    }
}
