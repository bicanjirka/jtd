package td.tower.sniper;

import td.enemy.EnemyMob;
import td.tower.TowerTerm;

import java.util.List;

/**
 * How a shot landed on the enemy it was aimed at.
 *
 * @param target   the enemy aimed at
 * @param critical whether it counts as a crit for whatever triggers off one
 * @param killed   whether the enemy died
 * @param rounds   what counted shot it was fired as, if any; a hop is what the shot it hopped from was
 * @param hop      whether it hopped here from another enemy, not aimed by the tower
 */
record ShotResult(EnemyMob target, boolean critical, boolean killed, List<TowerTerm> rounds, boolean hop) {

    public ShotResult {
        rounds = List.copyOf(rounds);
    }

    /** How a shot the tower aimed at {@code target} landed. */
    static ShotResult of(EnemyMob target, boolean critical, boolean killed, List<TowerTerm> rounds) {
        return new ShotResult(target, critical, killed, rounds, false);
    }

    /** The same landing, of a hop. */
    ShotResult asHop() {
        return new ShotResult(this.target, this.critical, this.killed, this.rounds, true);
    }

    /** The same landing with {@code critical} and {@code killed} as the mechanics settled them. */
    ShotResult settledAs(boolean critical, boolean killed) {
        return new ShotResult(this.target, critical, killed, this.rounds, this.hop);
    }

    /** Whether it was fired as {@code round}. */
    boolean firedAs(TowerTerm round) {
        return this.rounds.contains(round);
    }
}
