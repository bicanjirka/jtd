package td.tower.burst;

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
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/**
 * The fork's passive and its currency: the stack a stone's or an Arc's hit leaves on its enemy, how each stack settles
 * (Static's discharge, Soulbrand's burst), the spark or soul that flies home with what it dealt, and what a stone's
 * damage earns. What it holds is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstPassive {

    private static final float WISP_CELLS_PER_TICK = 0.3f;

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final AbilityBars abilityBars;
    private Stacks stacks = new Stacks();

    BurstPassive(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerStatPublisher published, TowerHits hits,
                 AbilityBars abilityBars) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.published = published;
        this.hits = hits;
        this.abilityBars = abilityBars;
    }

    /** {@code enemy} carries one more of the passive's stacks, up to {@code spec}'s most, once a hit reached its health. */
    void tag(EnemyMob enemy, HitResult hit, BurstSpec spec) {
        if (spec.passive() != Passive.NONE && hit.landed().amount() > 0) {
            this.stacks.tags.tag(enemy, spec.mostStacks());
        }
    }

    /** What a stone's hits credited, {@code credited} in damage units, earns of the fork's currency. */
    void earnFor(long credited, BurstSpec spec) {
        if (spec.passive() != Passive.NONE && credited > 0L) {
            this.abilityBars.earn(ChargeRate.forDamage(credited, spec.damagePerUnit()));
        }
    }

    /**
     * One blast or bolt struck {@code struck}: under Static, the stack of each that is now badly hurt discharges at
     * once, and one spark flies home from {@code at} with all they dealt.
     */
    void struck(List<EnemyMob> struck, Vec2 at, BurstSpec spec) {
        if (spec.passive() != Passive.STATIC) {
            return;
        }
        this.sendHome(at, Passive.STATIC, this.stacks.tags.takeBadlyHurt(struck,
                (enemy, stacks) -> this.discharge(enemy, stacks, spec)));
    }

    /** Static discharges what it tagged once badly hurt; Soulbrand bursts what it tagged once killed. */
    void settle(BurstSpec spec) {
        if (this.stacks.tags.isEmpty()) {
            return;
        }
        switch (spec.passive()) {
            case STATIC -> this.stacks.tags.settleStatic((enemy, stacks) -> {
                long dealt = this.discharge(enemy, stacks, spec);
                this.sendHome(enemy.position(), Passive.STATIC, dealt);
                return dealt;
            });
            case SOULBRAND -> this.stacks.tags.settleSoulbrand((dead, stacks) -> this.burstSoul(dead, stacks, spec));
            case NONE -> this.stacks.tags.clear();
        }
    }

    /** Static: this tower's {@code stacks} discharge into the enemy alone, as one hit; what it credited. */
    private long discharge(EnemyMob enemy, int stacks, BurstSpec spec) {
        return this.hits.land(enemy, spec.settling(stacks), this.published.stats().attack().withoutCrits())
                .credited();
    }

    /**
     * Soulbrand: this tower's {@code stacks} burst around where the enemy died, one hit on each, tagging nothing, and
     * their soul flies home; what they credited.
     */
    private long burstSoul(EnemyMob dead, int stacks, BurstSpec spec) {
        long dealt = InRangeTargetQuery.around(dead, SoulbrandMechanic.BURST_CELLS * this.site.cellPixels())
                .matching(this.enemies).stream()
                .filter(enemy -> !enemy.isDead())
                .mapToLong(enemy -> this.hits.land(enemy, spec.settling(stacks),
                        this.published.stats().attack().withoutCrits()).credited())
                .sum();
        this.sendHome(dead.position(), Passive.SOULBRAND, dealt);
        return dealt;
    }

    /** A spark or soul flies home from {@code from} with {@code dealt}, in damage units; one with nothing stays. */
    private void sendHome(Vec2 from, Passive passive, long dealt) {
        if (dealt <= 0L) {
            return;
        }
        this.stacks.wisps.add(new PendingWisp(new Wisp(from, passive, BurstFlight.over(this.clock, this.site, from,
                BurstFlight.centerOf(this.site), WISP_CELLS_PER_TICK)), dealt));
    }

    /** Every soul or spark that reaches home now charges the bars with what it carries, at {@code spec}'s rate. */
    void landArrived(BurstSpec spec) {
        Arrivals.takeDue(this.stacks.wisps, wisp -> wisp.wisp().flight().landsAt(), this.clock.now())
                .forEach(wisp -> this.abilityBars.earn(ChargeRate.forDamage(wisp.dealt(), spec.damagePerUnit())));
    }

    /** The souls and sparks flying home. */
    List<Wisp> wispsInFlight() {
        return this.stacks.wisps.stream().map(PendingWisp::wisp).toList();
    }

    /** A wave's end: no stack held and nothing flying home. */
    void endFight() {
        this.stacks = new Stacks();
    }

    /** A soul or spark on its way, and the damage it carries, in damage units. */
    private record PendingWisp(Wisp wisp, long dealt) {
    }

    /** The stacks it holds and what flies home; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Stacks {
        private final TagLedger tags = new TagLedger();
        private final List<PendingWisp> wisps = new ArrayList<>();
    }
}
