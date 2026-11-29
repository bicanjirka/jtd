package td.tower.targeting;

import td.enemy.EnemyMob;
import td.enemy.EnemyPosition;
import td.enemy.EnemyRegistry;
import td.path.Bearing;

import java.util.ArrayList;
import java.util.List;

/**
 * Enemies within a cone from a point, tested against its current heading: the angle the head is drawn at, never what
 * a turn swept since the last tick. Combine with an {@link InRangeTargetQuery} to bound its reach.
 */
public final class InWedgeTargetQuery implements TargetQuery {

    private final int x;
    private final int y;
    private final double headingRadians;
    private final double halfWidthRadians;

    public InWedgeTargetQuery(int x, int y, double headingRadians, double halfWidthRadians) {
        if (halfWidthRadians <= 0) {
            throw new IllegalArgumentException("halfWidthRadians must be positive: " + halfWidthRadians);
        }
        this.x = x;
        this.y = y;
        this.headingRadians = headingRadians;
        this.halfWidthRadians = halfWidthRadians;
    }

    @Override
    public List<EnemyMob> matching(EnemyRegistry enemyRegistry) {
        List<EnemyMob> matches = new ArrayList<>();
        for (EnemyMob e : enemyRegistry.getEnemies()) {
            if (e.validTarget() && this.withinWedge(e)) {
                matches.add(e);
            }
        }
        return matches;
    }

    private boolean withinWedge(EnemyPosition e) {
        double bearing = Bearing.between(this.x, this.y, e.getX(), e.getY());
        double diff = Bearing.normalized(bearing - this.headingRadians);
        return Math.abs(diff) <= this.halfWidthRadians;
    }
}
