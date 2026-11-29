package td.tower.splash;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.Arrivals;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.TurnClock;
import td.tower.ability.AbilityUnits;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/**
 * The fork's passive and its currency: the stack a stone's hit leaves on its enemy, how each stack settles (Static's
 * discharge, Soulbrand's burst), the spark or soul that flies home with its pay, and what a stone's damage earns. What
 * it holds is fight state, which
 * {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SplashPassive {

    private static final float WISP_CELLS_PER_TICK = 0.3f;

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final AbilityBars abilityBars;
    private Stacks stacks = new Stacks();

    SplashPassive(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerStatPublisher published, TowerHits hits,
                  AbilityBars abilityBars) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.published = published;
        this.hits = hits;
        this.abilityBars = abilityBars;
    }

    /** {@code enemy} carries the passive's stack once a hit reached its health. */
    void tag(EnemyMob enemy, HitResult hit, SplashSpec spec) {
        if (spec.passive() != Passive.NONE && hit.landed().amount() > 0) {
            this.stacks.tags.tag(enemy);
        }
    }

    /** What a stone's hits credited, {@code credited} in damage units, earns of the fork's currency. */
    void earnFor(long credited, SplashSpec spec) {
        if (spec.passive() != Passive.NONE && credited > 0L) {
            this.abilityBars.earn(AbilityUnits.forDamage((int) Math.min(Integer.MAX_VALUE, credited), spec.damagePerUnit()));
        }
    }

    /** Static discharges what it tagged once badly hurt; Soulbrand bursts what it tagged once killed. */
    void settle(SplashSpec spec) {
        if (this.stacks.tags.isEmpty()) {
            return;
        }
        switch (spec.passive()) {
            case STATIC -> this.stacks.tags.settleStatic(this::discharge);
            case SOULBRAND -> this.stacks.tags.settleSoulbrand(this::burstSoul);
            case NONE -> this.stacks.tags.clear();
        }
    }

    /** Static: this tower's stack discharges into the enemy alone, and a spark runs home with Sparks. */
    private void discharge(EnemyMob enemy) {
        this.hits.deal(enemy, StaticMechanic.discharge(), this.published.stats().attack().withoutCrits());
        this.sendHome(enemy, Passive.STATIC);
    }

    /** Soulbrand: this tower's stack bursts around where the enemy died, tagging nothing, and its soul flies home. */
    private void burstSoul(EnemyMob dead) {
        InRangeTargetQuery.around(dead, SoulbrandMechanic.BURST_CELLS * this.site.cellPixels())
                .matching(this.enemies).stream()
                .filter(enemy -> !enemy.isDead())
                .forEach(enemy -> this.hits.deal(enemy, SoulbrandMechanic.burst(), this.published.stats().attack().withoutCrits()));
        this.sendHome(dead, Passive.SOULBRAND);
    }

    private void sendHome(EnemyMob enemy, Passive passive) {
        Vec2 from = enemy.position();
        this.stacks.wisps.add(new PendingWisp(new Wisp(from, passive, SplashFlight.over(this.clock, this.site, from,
                SplashFlight.centerOf(this.site), WISP_CELLS_PER_TICK)),
                PassivePayout.forMaxHealth(enemy.getMaxHealthPoints())));
    }

    /** Every soul or spark that reaches home now pays what it carries. */
    void landArrived() {
        Arrivals.takeDue(this.stacks.wisps, wisp -> wisp.wisp().flight().landsAt(), this.clock.now())
                .forEach(wisp -> this.abilityBars.earn(wisp.pays()));
    }

    /** The souls and sparks flying home. */
    List<Wisp> wispsInFlight() {
        return this.stacks.wisps.stream().map(PendingWisp::wisp).toList();
    }

    /** A wave's end: no stack held and nothing flying home. */
    void endFight() {
        this.stacks = new Stacks();
    }

    private record PendingWisp(Wisp wisp, AbilityUnits pays) {
    }

    /** The stacks it holds and what flies home; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Stacks {
        private final TagLedger tags = new TagLedger();
        private final List<PendingWisp> wisps = new ArrayList<>();
    }
}
