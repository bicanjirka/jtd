package td.tower.sniper;

import td.enemy.EnemyMob;

import java.util.Optional;

/**
 * A target that walked out of the Sniper's range, which it keeps shooting at before any other.
 *
 * @param enemy     the enemy it pursues
 * @param shotsLeft how many more shots it fires at it
 */
record Pursuit(EnemyMob enemy, int shotsLeft) {

    /** The pursuit after one more shot at its enemy; empty once its last shot has been fired. */
    Optional<Pursuit> afterShot() {
        return this.shotsLeft > 1 ? Optional.of(new Pursuit(this.enemy, this.shotsLeft - 1)) : Optional.empty();
    }
}
