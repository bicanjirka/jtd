package td.tower.sniper;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.TargetEligibility;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.targeting.PickContext;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.TargetSelector;
import td.tower.targeting.Viewpoint;

import java.util.Optional;

/** Whom the Sniper may shoot and whom it picks among them, as its range and its targeting node make it now. */
final class SniperSights {

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final EnemyRegistry enemies;

    SniperSights(TowerSite site, TowerStatPublisher published, EnemyRegistry enemies) {
        this.site = site;
        this.published = published;
        this.enemies = enemies;
    }

    /** Whom it may shoot and how it picks. */
    SniperSpec spec() {
        Viewpoint view = this.site.viewpoint(this.published.stats().rangeReal());
        SniperSpec spec = SniperSpec.from(view);
        return this.published.upgrades().targeting()
                .map(priority -> spec.aimingAt(new SniperAim(priority.selector(this.pickContext(view)), priority.label())))
                .orElse(spec);
    }

    /** The board's scale and what its next shot deals on a crit, before armor and hit bonuses. */
    private PickContext pickContext(Viewpoint view) {
        return new PickContext(view.cellSize(), this.published.stats().critDamage());
    }

    /** The enemy it would shoot now, if any is in its reach. */
    Optional<EnemyMob> findEnemy() {
        return this.pickAmong(this.enemies);
    }

    /** Of {@code candidates}, the one in its reach it would shoot first, if any is. */
    Optional<EnemyMob> pickAmong(EnemyRegistry candidates) {
        SniperSpec spec = this.spec();
        TargetSelector selector = PreferringSelector.priority(spec.aim().selector());
        return selector.selectFrom(spec.reach().matching(candidates));
    }

    /** Whether {@code enemy} is in its reach now: in range and in sight. */
    boolean reaches(EnemyMob enemy) {
        return !this.spec().reach().matching(only(enemy)).isEmpty();
    }

    /** Whether it may aim at {@code enemy} wherever on the board it is: alive and in sight. */
    boolean sees(TargetEligibility enemy) {
        return enemy.canBeTargeted();
    }

    /**
     * The enemy in sight with the most health left, wherever on the board it is; the first of those tied. Asked every
     * tick while a charged aim finds none, so it walks the roster once and builds no list.
     */
    Optional<EnemyMob> healthiestInSight() {
        EnemyMob[] all = this.enemies.getEnemies();
        int first = 0;
        while (first < all.length && !this.sees(all[first])) {
            first++;
        }
        if (first == all.length) {
            return Optional.empty();
        }
        EnemyMob healthiest = all[first];
        for (int i = first + 1; i < all.length; i++) {
            if (all[i].getHealth() > healthiest.getHealth() && this.sees(all[i])) {
                healthiest = all[i];
            }
        }
        return Optional.of(healthiest);
    }

    private static EnemyRegistry only(EnemyMob enemy) {
        return () -> new EnemyMob[]{enemy};
    }
}
