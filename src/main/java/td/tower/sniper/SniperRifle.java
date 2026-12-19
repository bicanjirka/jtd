package td.tower.sniper;

import td.damage.DamageType;
import td.enemy.CastClaim;
import td.enemy.EnemyMob;
import td.tower.ShotArming;
import td.tower.TowerCapability;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.upgrade.OwnedMechanics;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Makes the Sniper's one shot at a target and sends it on its way: armed, adjusted for the focus it is fired under and
 * how far it reaches, as its rounds make it, then shaped by the owned mechanics in purchase order.
 */
final class SniperRifle {

    /** What a counted shot can be, as its bullet and the rifle show it. */
    private static final List<TowerTerm> ROUNDS = List.of(TowerTerm.FOURTH_SHOT, TowerTerm.SILVER_ROUND,
            TowerTerm.HOLLOW_POINT);

    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final SteadyAim aim;
    private final SniperFlights flights;
    private final OwnedMechanics<SniperMechanic> mechanics;

    SniperRifle(TowerStatPublisher published, ShotArming arming, SteadyAim aim, SniperFlights flights,
                OwnedMechanics<SniperMechanic> mechanics) {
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
        return this.shoot(target, UnaryOperator.identity(), CastClaim.none());
    }

    /**
     * Fires a spell's shot at {@code target}, outside the reload: the shot {@link #fire} would make, as {@code spell}
     * changes it before the owned mechanics shape it. It counts toward the rifle's rhythm as any shot does, and holds
     * {@code claim} until it arrives.
     */
    void cast(EnemyMob target, UnaryOperator<SniperShot> spell, CastClaim claim) {
        this.shoot(target, spell, claim);
    }

    private double shoot(EnemyMob target, UnaryOperator<SniperShot> change, CastClaim claim) {
        List<SniperMechanic> owned = this.mechanics.all();
        List<TowerTerm> rounds = ROUNDS.stream().filter(this.arming::primes).toList();
        TowerStats stats = this.arming.beginShot();
        // After the charge the shot spent, under the stacks it is fired with.
        double firedRate = this.published.stats().attackRate();
        int stacks = this.aim.lock();
        HitAdjustment adjustment = this.arming.adjustment(target, HitKind.DIRECT, stats, stacks);
        SniperShot unshaped = SniperShot.of(adjustment.applyTo(stats.attack())).scaledBy(adjustment.damageFactor())
                .withAttackSpeedBonus(adjustment.attackSpeed()).asRounds(rounds);
        if (stats.has(TowerCapability.MAGIC_DAMAGE)) {
            unshaped = unshaped.withType(DamageType.MAGIC);
        }
        SniperShot shot = change.apply(unshaped);
        for (SniperMechanic mechanic : owned) {
            shot = mechanic.shape(shot, target);
        }
        this.flights.send(ShotChain.of(shot), stats, target, claim);
        return firedRate + shot.attackSpeedBonus();
    }
}
