package td.tower.seeker;

import td.damage.Damage;
import td.effect.Effect;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.HitResult;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.util.ThreadConfined;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * What an Aerie's missile does where it lands: its kind's hit, and a freeze unless a Shield took the whole of it, which
 * the ice watches and the brood counts.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SeekerImpact {

    private final ShotArming arming;
    private final TowerHits hits;
    private final SeekerIce ice;
    private final SeekerBrood brood;
    private final Supplier<SeekerSpec> spec;

    SeekerImpact(ShotArming arming, TowerHits hits, SeekerIce ice, SeekerBrood brood, Supplier<SeekerSpec> spec) {
        this.arming = arming;
        this.hits = hits;
        this.ice = ice;
        this.brood = brood;
        this.spec = spec;
    }

    /** A missile of {@code kind} lands on {@code target} with the {@code stats} it was launched with; a dodge does nothing. */
    void land(EnemyMob target, MissileKind kind, TowerStats stats) {
        Optional<IceKind> iceBefore = SeekerIce.iceOn(target);
        HitAdjustment adjustment = this.arming.adjustment(target, HitKind.MISSILE, 0f, stats);
        int amount = Math.round(kind.damageWith(stats) * adjustment.damageFactor());
        HitResult hit = this.hits.land(target, Damage.magic(amount), kind.profileOf(stats, adjustment).asAimed());
        if (hit.dodged()) {
            return;
        }
        boolean shieldTookAll = hit.absorbed() > 0 && hit.landed().amount() == 0;
        if (!shieldTookAll && !target.isDead()) {
            int ticks = Math.round(stats.value(TowerStat.FREEZE_DURATION));
            this.hits.apply(target, sink -> Effect.freeze(ticks, kind.ice(), sink));
            if (kind.withers()) {
                this.hits.apply(target, sink -> Effect.withered(ticks, sink));
            }
            if (this.ice.froze(target, kind, stats, iceBefore)) {
                this.brood.countFreeze(this.spec.get());
            }
        }
        this.arming.report(target, HitKind.MISSILE, hit.critical(), target.isDead());
    }
}
