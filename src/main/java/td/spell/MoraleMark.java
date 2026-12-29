package td.spell;

import td.enemy.EnemyMob;
import td.tower.Tower;

import java.util.Optional;

/**
 * One cast of Morale that still works, for the board: on an enemy or on a tower, from the tick it was cast to the tick it ends.
 *
 * @param from  the tick it was cast
 * @param until the tick it ends
 */
public record MoraleMark(Optional<EnemyMob> enemy, Optional<Tower> tower, int from, int until) implements LevelSpellMark {

    /** The broken morale of {@code enemy} from {@code from} to {@code until}. */
    static MoraleMark onEnemy(EnemyMob enemy, int from, int until) {
        return new MoraleMark(Optional.of(enemy), Optional.empty(), from, until);
    }

    /** The lifted morale of {@code tower} from {@code from} to {@code until}. */
    static MoraleMark onTower(Tower tower, int from, int until) {
        return new MoraleMark(Optional.empty(), Optional.of(tower), from, until);
    }

    /** Whether {@code other} is on the same enemy or tower. */
    boolean isOnTheSameAs(MoraleMark other) {
        return this.enemy.equals(other.enemy) && this.tower.equals(other.tower);
    }

    /** Whether it still holds on {@code tick}: its time is not over, and an enemy it holds is still there. */
    boolean holds(int tick) {
        return tick < this.until && this.enemy.filter(held -> !held.validTarget()).isEmpty();
    }
}
