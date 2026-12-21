package td.spell;

import td.enemy.EnemyMob;
import td.tower.Tower;

import java.util.Optional;

/**
 * One hold of the Tether, for the board: on an enemy or on a tower, from the tick it was cast to the tick it ends.
 *
 * @param from  the tick it was cast
 * @param until the tick it ends
 */
public record TetherMark(Optional<EnemyMob> enemy, Optional<Tower> tower, int from, int until) {

    /** A hold on {@code enemy} from {@code from} to {@code until}. */
    static TetherMark onEnemy(EnemyMob enemy, int from, int until) {
        return new TetherMark(Optional.of(enemy), Optional.empty(), from, until);
    }

    /** A Frenzy on {@code tower} from {@code from} to {@code until}. */
    static TetherMark onTower(Tower tower, int from, int until) {
        return new TetherMark(Optional.empty(), Optional.of(tower), from, until);
    }

    /** Whether it still holds on {@code tick}: its time is not over, and an enemy it holds is still there. */
    boolean holds(int tick) {
        return tick < this.until && this.enemy.filter(held -> !held.validTarget()).isEmpty();
    }
}
