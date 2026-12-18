package td.enemy;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageTally;
import td.util.RandomSource;
import td.util.ThreadConfined;

/**
 * The mob's side of a hit: whether it is away or dodges it, what lands through {@link HitLanding}, what the hit wakes in
 * the mob, and whether it killed. A no-op on a dead mob, so only the first of several same-tick hits counts as the
 * kill. A dodged hit changes nothing but the dodge count: it is not even a hit for the idle timer.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobHitTaker {

    private final DefinedEnemyMob mob;
    private final HitLanding landing;
    private final HitFeed feed;
    private final Runnable kill;

    private int dodges;

    /**
     * Built once its health, stats and moments are.
     *
     * @param kill how the mob dies when a hit takes the last of its health
     */
    MobHitTaker(DefinedEnemyMob mob, RandomSource random, DamageTally tally, HitFeed feed, Runnable kill) {
        this.mob = mob;
        this.landing = new HitLanding(mob.life().health(), mob.stats().live(), mob.moments(), mob.stats(), random, tally);
        this.feed = feed;
        this.kill = kill;
    }

    /**
     * @return what reached health, capped at remaining health so overkill is not credited, and what a shield absorbed;
     * {@link HitResult#none()} if the mob is dead, away or untargetable
     */
    HitResult take(Damage damage, AttackProfile attacker) {
        MobLife life = this.mob.life();
        if (life.errand().isAway()) {
            return HitResult.none();
        }
        if (life.isReachable() && this.landing.dodges(damage, attacker, this.mob.trace().observer())) {
            this.dodges++;
            return HitResult.dodge();
        }
        life.hit();
        HitResult result = this.land(damage, attacker);
        if (attacker.interrupts()) {
            this.mob.abilities().requestBreak();
        }
        // Health-dependent traits re-derive from the new health.
        this.mob.stats().invalidate();
        return result;
    }

    /** How many hits it has dodged. */
    int dodges() {
        return this.dodges;
    }

    /** Lands it through {@link HitLanding} while it is a valid target; a hit that empties its health kills it. */
    private HitResult land(Damage damage, AttackProfile attacker) {
        MobLife life = this.mob.life();
        if (life.isDead()) {
            return HitResult.none();
        }
        HitResult result = HitResult.none();
        if (life.isReachable()) {
            result = this.landing.land(damage, attacker, this.mob.trace().observer());
            this.mob.mechanics().hurtBy(this.mob, attacker.origin(), result.credited());
            this.feed.landed(this.mob, result, attacker.delivery(), life.health().depleted());
        }
        if (life.health().depleted()) {
            this.mob.trace().observer().killed(attacker.origin(), result.overkill());
            this.kill.run();
        } else if (result.critical()) {
            this.mob.stats().critSurvived(life.ticksLived());
        }
        return result;
    }
}
