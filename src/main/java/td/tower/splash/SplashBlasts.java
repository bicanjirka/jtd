package td.tower.splash;

import td.damage.Damage;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.tower.MomentMemory;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TurnClock;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a Burst's stone lands: a hit on everyone within its edge, the core in full, whose damage tags for the passive
 * and earns the currency; a charged stone's Arc starts there, and the blast is drawn a moment. The blasts drawn are
 * fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SplashBlasts {

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final ShotArming arming;
    private final TowerHits hits;
    private final SplashPassive passive;
    private final SplashLightning lightning;
    private List<Blast> blasts = new ArrayList<>();

    SplashBlasts(TowerSite site, TurnClock clock, EnemyRegistry enemies, ShotArming arming, TowerHits hits,
                 SplashPassive passive, SplashLightning lightning) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.arming = arming;
        this.hits = hits;
        this.passive = passive;
        this.lightning = lightning;
    }

    /** Lets go of the blasts the board no longer draws. */
    void forgetOld() {
        this.blasts.removeIf(blast -> MomentMemory.forgets(blast.tick(), this.clock.now()));
    }

    /**
     * {@code stone} lands with the stats it was thrown with: everything within its edge takes a hit, the core at full
     * damage; what it damaged carries the passive's stack, and what it dealt earns the currency. A charged stone starts
     * its Arc from there.
     */
    void land(Stone stone, SplashSpec spec) {
        TowerStats stats = stone.stats();
        float core = stats.value(TowerStat.AREA_RADIUS) * this.site.cellPixels();
        float edge = Math.max(core, stats.value(TowerStat.BLAST_EDGE) * this.site.cellPixels());
        Vec2 at = stone.to();
        List<EnemyMob> caught = InRangeTargetQuery.everyone(at, edge).matching(this.enemies);
        float core2 = core * core;
        long credited = 0L;
        for (EnemyMob enemy : caught) {
            double dx = enemy.getX() - at.x();
            double dy = enemy.getY() - at.y();
            float share = dx * dx + dy * dy <= core2 ? 1f : SplashTower.EDGE_SHARE;
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.BLAST, 0f, stats);
            int amount = Math.round(stats.damage() * share * adjustment.damageFactor());
            HitResult hit = this.hits.land(enemy, Damage.physical(amount), adjustment.applyTo(stats.attack()));
            if (hit.dodged()) {
                continue;
            }
            this.arming.report(enemy, HitKind.BLAST, hit.critical(), enemy.isDead());
            credited += hit.credited();
            this.passive.tag(enemy, hit, spec);
        }
        this.passive.earnFor(credited, spec);
        this.blasts.add(new Blast(at, core, edge, this.clock.now()));
        if (stone.charged()) {
            this.lightning.startArc(at, stats, spec.arc());
        }
    }

    /** The blasts that landed in the last few ticks. */
    List<Blast> recent() {
        return List.copyOf(this.blasts);
    }

    /** A wave's end: no blast to draw. */
    void endFight() {
        this.blasts = new ArrayList<>();
    }
}
