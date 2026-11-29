package td.tower.sniper;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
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
        SniperSpec spec = this.spec();
        TargetSelector selector = PreferringSelector.priority(spec.aim().selector());
        return selector.selectFrom(spec.reach().matching(this.enemies));
    }
}
