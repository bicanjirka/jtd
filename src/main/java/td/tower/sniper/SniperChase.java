package td.tower.sniper;

import td.enemy.EnemyMob;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.Optional;

/**
 * Whom the rifle aims at: the enemy it picks in its reach, or one that walked out of it, which it pursues before any
 * other while it owns Pursuit. Fight state: a freeze ends a pursuit, and a wave's end forgets both.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SniperChase {

    private final SniperSights sights;
    private final OwnedMechanics<SniperMechanic> mechanics;
    private Optional<EnemyMob> target = Optional.empty();
    private Optional<Pursuit> pursuit = Optional.empty();

    SniperChase(SniperSights sights, OwnedMechanics<SniperMechanic> mechanics) {
        this.sights = sights;
        this.mechanics = mechanics;
    }

    /** The enemy it aims at now, if any. */
    Optional<EnemyMob> target() {
        return this.target;
    }

    /** The enemy it pursues past its range, while it does. */
    Optional<EnemyMob> pursued() {
        return this.pursuit.map(Pursuit::enemy);
    }

    /** A pursued enemy that died or hid ends the pursuit, and is its target no more. */
    void loseOutOfSight() {
        Optional<Pursuit> kept = this.pursuit.filter(chased -> this.sights.sees(chased.enemy()));
        if (kept.isEmpty() && this.pursuit.isPresent()) {
            this.target = Optional.empty();
        }
        this.pursuit = kept;
    }

    /** The enemy to aim at this turn: picked anew when the rifle is {@code ready} or its target is gone. */
    Optional<EnemyMob> aim(boolean ready) {
        if (ready || this.target.filter(EnemyMob::validTarget).isEmpty()) {
            this.target = this.next();
        }
        return this.target;
    }

    /** The enemy it pursues, else the target that just walked out of range when it pursues, else the one it picks. */
    private Optional<EnemyMob> next() {
        if (this.pursuit.isPresent()) {
            return this.pursued();
        }
        int shots = this.pursuitShots();
        if (shots > 0) {
            Optional<EnemyMob> leaver = this.target.filter(this::walkedOut);
            this.pursuit = leaver.map(enemy -> new Pursuit(enemy, shots));
            if (leaver.isPresent()) {
                return leaver;
            }
        }
        return this.sights.findEnemy();
    }

    /** Whether {@code enemy} has left its range alive and in sight. */
    private boolean walkedOut(EnemyMob enemy) {
        return !this.sights.reaches(enemy) && this.sights.sees(enemy);
    }

    private int pursuitShots() {
        int shots = 0;
        for (SniperMechanic mechanic : this.mechanics.all()) {
            shots += mechanic.pursuitShots();
        }
        return shots;
    }

    /** A shot was fired at its target: the last shot of a pursuit ends it. */
    void fired() {
        if (this.pursuit.isPresent()) {
            this.pursuit = this.pursuit.flatMap(Pursuit::afterShot);
            this.target = this.pursued();
        }
    }

    /** The tower is stopped: a pursuit ends, and its enemy is its target no more. */
    void letGo() {
        if (this.pursuit.isPresent()) {
            this.pursuit = Optional.empty();
            this.target = Optional.empty();
        }
    }

    /** A wave's end: no target and no pursuit. */
    void endFight() {
        this.target = Optional.empty();
        this.pursuit = Optional.empty();
    }
}
