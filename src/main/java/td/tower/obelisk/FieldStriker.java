package td.tower.obelisk;

import td.damage.Damage;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.List;

/** How an Obelisk's field works on one enemy inside it: its shots' damage, which no armor or plating holds, and what holds the enemy there. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class FieldStriker {

    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerHits hits;

    FieldStriker(TowerStatPublisher published, ShotArming arming, TowerHits hits) {
        this.published = published;
        this.arming = arming;
        this.hits = hits;
    }

    /**
     * This tick's shots on {@code enemy}, each with the stats it began with: a charge one shot spent is not the next
     * shot's. Shots that began alike fold their hit bonuses once, before the first of them lands.
     */
    void hit(EnemyMob enemy, List<TowerStats> shots) {
        HitAdjustment adjustment = HitAdjustment.none();
        for (int hit = 0; hit < shots.size() && !enemy.isDead(); hit++) {
            TowerStats shot = shots.get(hit);
            if (hit == 0 || shot != shots.get(hit - 1)) {
                adjustment = this.arming.adjustment(enemy, HitKind.FIELD, shot);
            }
            int perTick = Math.round(shot.damage() / TickRate.TICKS_PER_SECOND * adjustment.damageFactor());
            this.hits.deal(enemy, Damage.physical(perTick), shot.attack().pastArmorAndPlating().asPeriodic());
        }
    }

    /**
     * What holds while an enemy is inside: the drag Toll deepens, as long after it leaves as the stone says, and Hush's
     * Silence. Each is refreshed every tick it stays.
     */
    void hold(EnemyMob enemy, ObeliskSpec spec) {
        float drag = Math.min(ObeliskSpec.DRAG_CAP,
                this.published.stats().value(TowerStat.DRAG)
                        + this.published.stats().value(TowerStat.DRAG_PER_TOLL) * enemy.effectStacks(EffectKind.TOLL));
        this.hits.apply(enemy, sink -> Effect.dragged(drag, spec.dragLingerTicks(), sink));
        if (spec.silences()) {
            this.hits.apply(enemy, sink -> Effect.silenced(ObeliskSpec.LINGER_TICKS, sink));
        }
    }
}
