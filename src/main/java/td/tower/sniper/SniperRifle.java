package td.tower.sniper;

import td.damage.DamageType;
import td.enemy.EnemyMob;
import td.tower.ShotArming;
import td.tower.TowerCapability;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.upgrade.OwnedMechanics;

import java.util.List;

/**
 * Makes the Sniper's one shot at a target and sends it on its way: armed, adjusted for the focus it is fired under and
 * how far it reaches, as its rounds make it, then shaped by the owned mechanics in purchase order.
 */
final class SniperRifle {

    /** What a counted shot can be, as its bullet and the rifle show it. */
    private static final List<TowerTerm> ROUNDS = List.of(TowerTerm.FOURTH_SHOT, TowerTerm.SILVER_ROUND,
            TowerTerm.HOLLOW_POINT);

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final SteadyAim aim;
    private final SniperFlights flights;
    private final OwnedMechanics<SniperMechanic> mechanics;

    SniperRifle(TowerSite site, TowerStatPublisher published, ShotArming arming, SteadyAim aim, SniperFlights flights,
                OwnedMechanics<SniperMechanic> mechanics) {
        this.site = site;
        this.published = published;
        this.arming = arming;
        this.aim = aim;
        this.flights = flights;
        this.mechanics = mechanics;
    }

    /**
     * Fires one shot at {@code target}. Its stats hold the Steady Aim stacks it is fired under; the stacks it builds
     * are in the stats from then on. Answers the rate the wait after it runs at: the rate it was fired with, its own
     * bonus added.
     */
    double fire(EnemyMob target) {
        List<SniperMechanic> owned = this.mechanics.all();
        List<TowerTerm> rounds = ROUNDS.stream().filter(this.arming::primes).toList();
        TowerStats stats = this.arming.beginShot();
        // After the charge the shot spent, under the stacks it is fired with.
        double firedRate = this.published.stats().attackRate();
        AimLock lock = this.aim.lock(target);
        float rangeShare = (float) (Math.hypot(target.getX() - this.site.centerX(), target.getY() - this.site.centerY())
                / stats.rangeReal());
        HitAdjustment adjustment = this.arming.adjustment(target, HitKind.DIRECT, rangeShare, stats, lock.stacks(),
                lock.fresh());
        SniperShot unshaped = SniperShot.of(adjustment.applyTo(stats.attack())).scaledBy(adjustment.damageFactor())
                .withAttackSpeedBonus(adjustment.attackSpeed()).asRounds(rounds);
        if (stats.has(TowerCapability.MAGIC_DAMAGE)) {
            unshaped = unshaped.withType(DamageType.MAGIC);
        }
        ShotChain chain = ShotChain.of(unshaped);
        SniperShot shot = chain.shapedFor(target, owned);
        this.flights.send(shot, stats, target, chain);
        return firedRate + shot.attackSpeedBonus();
    }
}
