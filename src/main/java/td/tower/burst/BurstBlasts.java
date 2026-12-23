package td.tower.burst;

import td.damage.Damage;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.tower.Arrivals;
import td.tower.MomentMemory;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TowerStatuses;
import td.tower.TowerTerm;
import td.tower.TurnClock;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/**
 * A Burst's stones, thrown and landed: a hit on everyone within its edge, the core in full, whose damage tags for the
 * passive, sets off the stacks it reaches under Static's line and flies home to charge the bars; a charged stone's Arc
 * starts there, and the blast is drawn a moment. The stones in flight and the blasts drawn are fight state, which
 * {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstBlasts {

    /** How far a stone flies over the ground in a tick, in cells: a walking enemy is still in the core when it lands. */
    private static final float STONE_CELLS_PER_TICK = 0.2f;

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final ShotArming arming;
    private final TowerStatuses statuses;
    private final TowerHits hits;
    private final BurstPassive passive;
    private final BurstLightning lightning;
    private List<Stone> stones = new ArrayList<>();
    private List<Blast> blasts = new ArrayList<>();

    BurstBlasts(TowerSite site, TurnClock clock, EnemyRegistry enemies, ShotArming arming, TowerStatuses statuses,
                TowerHits hits, BurstPassive passive, BurstLightning lightning) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.arming = arming;
        this.statuses = statuses;
        this.hits = hits;
        this.passive = passive;
        this.lightning = lightning;
    }

    /** Lets go of the blasts the board no longer draws. */
    void forgetOld() {
        this.blasts.removeIf(blast -> MomentMemory.forgets(blast.tick(), this.clock.now()));
    }

    /** Throws a stone at where {@code target} stands: it flies with the stats it was thrown with, charged or not. */
    void throwAt(EnemyMob target) {
        boolean charged = this.statuses.holds(TowerTerm.ARC);
        TowerStats stats = this.arming.beginShot();
        Vec2 to = target.position();
        this.stones.add(new Stone(to, stats, charged, BurstFlight.over(this.clock, this.site,
                BurstFlight.centerOf(this.site), to, STONE_CELLS_PER_TICK)));
    }

    /** Lands every stone whose flight ends now. */
    void landArrived(BurstSpec spec) {
        Arrivals.takeDue(this.stones, stone -> stone.flight().landsAt(), this.clock.now())
                .forEach(stone -> this.land(stone, spec));
    }

    /** The stones in flight, oldest first. */
    List<Stone> inFlight() {
        return List.copyOf(this.stones);
    }

    /**
     * {@code stone} lands with the stats it was thrown with: everything within its edge takes a hit, the core at full
     * damage; what it damaged carries the passive's stack, what it struck badly hurt discharges at once, and what it dealt
     * flies home as a spirit. A charged stone starts its Arc from there.
     */
    private void land(Stone stone, BurstSpec spec) {
        TowerStats stats = stone.stats();
        float core = stats.value(TowerStat.AREA_RADIUS) * this.site.cellPixels();
        float edge = Math.max(core, stats.value(TowerStat.BLAST_EDGE) * this.site.cellPixels());
        Vec2 at = stone.to();
        List<EnemyMob> caught = InRangeTargetQuery.everyone(at, edge).matching(this.enemies);
        float core2 = core * core;
        long credited = 0L;
        int hurt = 0;
        List<EnemyMob> struck = new ArrayList<>(caught.size());
        for (EnemyMob enemy : caught) {
            double dx = enemy.getX() - at.x();
            double dy = enemy.getY() - at.y();
            float share = dx * dx + dy * dy <= core2 ? 1f : SplashMechanic.EDGE_SHARE;
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.BLAST, stats);
            int amount = Math.round(stats.damage() * share * adjustment.damageFactor());
            HitResult hit = this.hits.land(enemy, Damage.physical(amount), adjustment.applyTo(stats.attack()));
            if (hit.dodged()) {
                continue;
            }
            this.arming.report(enemy, HitKind.BLAST, enemy.isDead());
            credited += hit.credited();
            hurt += hit.credited() > 0 ? 1 : 0;
            this.passive.tag(enemy, hit, spec);
            struck.add(enemy);
        }
        this.hits.noteBlast(credited, hurt);
        this.passive.sendHome(at, spec, credited);
        this.passive.struck(struck, at, spec);
        this.blasts.add(new Blast(at, core, edge, this.clock.now()));
        if (stone.charged()) {
            this.lightning.startArc(at, stats, spec.arc());
        }
    }

    /** The blasts that landed in the last few ticks. */
    List<Blast> recent() {
        return List.copyOf(this.blasts);
    }

    /** A wave's end: no stone in flight and no blast to draw. */
    void endFight() {
        this.stones = new ArrayList<>();
        this.blasts = new ArrayList<>();
    }
}
