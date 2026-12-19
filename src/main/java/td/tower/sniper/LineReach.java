package td.tower.sniper;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.TargetQuery;

import java.util.List;

/**
 * The enemies in sight within {@code width} of the line from {@code from} to {@code to}, ends included.
 *
 * @param from  where the line starts, in pixels
 * @param to    where it ends, in pixels
 * @param width how near the line an enemy's point must be, in pixels
 */
record LineReach(Vec2 from, Vec2 to, double width) implements TargetQuery {

    @Override
    public List<EnemyMob> matching(EnemyRegistry enemies) {
        double halfLength = Math.hypot(this.to.x() - this.from.x(), this.to.y() - this.from.y()) / 2;
        Vec2 middle = new Vec2((this.from.x() + this.to.x()) / 2, (this.from.y() + this.to.y()) / 2);
        return InRangeTargetQuery.visible(middle, (float) (halfLength + this.width)).matching(enemies).stream()
                .filter(enemy -> this.distanceTo(enemy.getX(), enemy.getY()) <= this.width)
                .toList();
    }

    /** How far {@code x, y} is from the nearest point of the line. */
    private double distanceTo(double x, double y) {
        double dx = this.to.x() - this.from.x();
        double dy = this.to.y() - this.from.y();
        double length2 = dx * dx + dy * dy;
        double along = length2 == 0 ? 0 : ((x - this.from.x()) * dx + (y - this.from.y()) * dy) / length2;
        double t = Math.clamp(along, 0, 1);
        return Math.hypot(x - (this.from.x() + t * dx), y - (this.from.y() + t * dy));
    }
}
