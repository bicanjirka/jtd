package td.tower.sniper;

import td.enemy.EnemyMob;
import td.tower.targeting.ExecuteThreshold;

/**
 * An execute a Sniper owns, as the rifle shows it: the line under which its crit kills, and how many enemies it has
 * killed so.
 */
public record ExecutionTally(ExecuteThreshold line, int count) {

    /** Whether a crit on {@code target} now would execute it: alive, and under the line. */
    public boolean canExecute(EnemyMob target) {
        return !target.isDead() && this.line.executes(target);
    }
}
