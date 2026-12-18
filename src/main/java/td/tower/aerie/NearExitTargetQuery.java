package td.tower.aerie;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.FinishLine;
import td.tower.targeting.TargetQuery;

import java.util.ArrayList;
import java.util.List;

/**
 * Every enemy on the board, hidden ones too, that is about to leak or within a fixed distance of its exit along its own
 * lane: the fixed distance keeps a long lane's last stretch from being too short to matter.
 */
final class NearExitTargetQuery implements TargetQuery {

    private final double pixels;

    /** The enemies about to leak, and those no more than {@code pixels} from their exit. */
    NearExitTargetQuery(double pixels) {
        this.pixels = pixels;
    }

    /** Whether any enemy in {@code enemies} matches, without listing them. */
    boolean anyIn(EnemyRegistry enemies) {
        for (EnemyMob enemy : enemies.getEnemies()) {
            if (this.matches(enemy)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<EnemyMob> matching(EnemyRegistry enemies) {
        List<EnemyMob> matches = new ArrayList<>();
        for (EnemyMob enemy : enemies.getEnemies()) {
            if (this.matches(enemy)) {
                matches.add(enemy);
            }
        }
        return matches;
    }

    private boolean matches(EnemyMob enemy) {
        boolean near = FinishLine.isPassedAt(enemy.pathShare()) || enemy.distanceToExit() <= this.pixels;
        return near && enemy.validTarget();
    }
}
