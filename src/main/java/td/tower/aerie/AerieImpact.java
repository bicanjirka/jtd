package td.tower.aerie;

import td.damage.Damage;
import td.effect.Effect;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.HitResult;
import td.tower.IceLedger;
import td.tower.MomentMemory;
import td.tower.ShotArming;
import td.tower.SpellCooldowns;
import td.tower.TowerHits;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * What an Aerie's missile does where it lands: its kind's hit, and a freeze unless a Shield took the whole of it, which
 * the ice watches, the brood counts and the stone's spell comes sooner by. Each hit is kept for a moment, past a wave's
 * end too,
 * for the presentation to tell of; nothing in the game reads it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AerieImpact {

    private final ShotArming arming;
    private final TowerHits hits;
    private final AerieIce ice;
    private final AerieBrood brood;
    private final SpellCooldowns cooldowns;
    private final Supplier<AerieSpec> spec;
    private final List<MissileHit> recent = new ArrayList<>();

    AerieImpact(ShotArming arming, TowerHits hits, AerieIce ice, AerieBrood brood, SpellCooldowns cooldowns,
                Supplier<AerieSpec> spec) {
        this.arming = arming;
        this.hits = hits;
        this.ice = ice;
        this.brood = brood;
        this.cooldowns = cooldowns;
        this.spec = spec;
    }

    /** Lets go of the hits whose moment is over at {@code gameTime}. */
    void forgetOld(int gameTime) {
        this.recent.removeIf(hit -> MomentMemory.forgets(hit.tick(), gameTime));
    }

    /**
     * A missile of {@code kind} lands on {@code target} at {@code gameTime} with the {@code stats} it was launched with; a
     * dodge does nothing.
     */
    void land(EnemyMob target, MissileKind kind, TowerStats stats, int gameTime) {
        Optional<IceKind> iceBefore = IceLedger.iceOn(target);
        HitAdjustment adjustment = this.arming.adjustment(target, HitKind.MISSILE, stats);
        int amount = Math.round(kind.damageWith(stats) * adjustment.damageFactor());
        HitResult hit = this.hits.land(target, Damage.magic(amount), kind.profileOf(stats, adjustment).asAimed());
        if (hit.dodged()) {
            return;
        }
        this.recent.add(new MissileHit(target.position(), gameTime));
        boolean shieldTookAll = hit.absorbed() > 0 && hit.landed().amount() == 0;
        if (!shieldTookAll && !target.isDead()) {
            int ticks = Math.round(stats.value(TowerStat.FREEZE_DURATION));
            this.hits.apply(target, sink -> Effect.freeze(ticks, kind.ice(), sink));
            if (kind.withers()) {
                this.hits.apply(target, sink -> Effect.withered(ticks, sink));
            }
            if (this.ice.froze(target, kind, stats, iceBefore)) {
                this.brood.countFreeze(this.spec.get());
                this.cooldowns.shorten(AerieSpells.FREEZE_SECONDS_OFF);
            }
        }
        this.arming.report(target, HitKind.MISSILE, target.isDead());
    }

    /** The missiles that hit in the last moments, the newest last. */
    List<MissileHit> recentHits() {
        return List.copyOf(this.recent);
    }
}
