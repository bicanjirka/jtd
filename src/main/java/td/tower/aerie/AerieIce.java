package td.tower.aerie;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HeldEffects;
import td.path.Vec2;
import td.tower.MomentMemory;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TurnClock;
import td.tower.proc.HitAdjustment;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What rides the ice the Aerie lands: it watches each freeze the Aerie made, and bursts or chills round it as the
 * freeze holds and ends. What it watches is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AerieIce {

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerHits hits;
    private Watch watch = new Watch();

    AerieIce(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerHits hits) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.hits = hits;
    }

    /** The ice {@code enemy} is frozen in, if it is frozen. */
    static Optional<IceKind> iceOn(HeldEffects enemy) {
        return enemy.activeEffect(EffectKind.FREEZE).map(Effect::ice);
    }

    /** Lets go of the bursts the board no longer draws at {@code gameTime}. */
    void forget(int gameTime) {
        this.watch.shatterMarks.removeIf(mark -> MomentMemory.forgets(mark.startedAtTick(), gameTime));
    }

    /**
     * A missile of {@code kind} fired with {@code stats} just froze {@code target}, which was in {@code iceBefore}:
     * watches the freeze, and answers whether it is a new one. A stronger ice taking over a held freeze is watched as
     * its own kind and is no new freeze.
     */
    boolean froze(EnemyMob target, MissileKind kind, TowerStats stats, Optional<IceKind> iceBefore) {
        Optional<IceKind> iceAfter = iceOn(target);
        if (iceBefore.isEmpty() && iceAfter.isPresent()) {
            this.watch.frozen.record(target, kind, stats);
            return true;
        }
        if (iceBefore.filter(before -> before != kind.ice()).isPresent()
                && iceAfter.filter(kind.ice()::equals).isPresent()) {
            this.watch.frozen.retake(target, kind, stats);
        }
        return false;
    }

    /** The freezes that ended: a Shatter bursts; an Ice Wake chills round the rest. */
    void settle(AerieSpec spec) {
        for (FrozenLedger.Freeze freeze : this.watch.frozen.settle()) {
            if (spec.ice() == IceRider.SHATTER) {
                this.shatter(freeze);
            }
        }
        if (spec.ice() == IceRider.ICE_WAKE) {
            float radius = this.wakeRadius();
            for (EnemyMob held : this.watch.frozen.holding()) {
                for (EnemyMob passing : InRangeTargetQuery.around(held, radius).matching(this.enemies)) {
                    this.hits.apply(passing, sink -> Effect.chill(IceWakeMechanic.CHILL, IceWakeMechanic.CHILL_TICKS,
                            sink));
                }
            }
        }
    }

    /**
     * The ice bursts: every other enemy close by takes the Shatter's own damage, flat from the freeze's stats, as the
     * missile that froze it. What the missile dealt never reaches it.
     */
    private void shatter(FrozenLedger.Freeze freeze) {
        Damage damage = Damage.magic(Math.round(freeze.stats().value(TowerStat.SHATTER_DAMAGE)));
        AttackProfile profile = freeze.kind().profileOf(freeze.stats(), HitAdjustment.none());
        float radius = ShatterMechanic.RADIUS_CELLS * this.site.cellPixels();
        InRangeTargetQuery.around(freeze.enemy(), radius).matching(this.enemies)
                .forEach(enemy -> this.hits.deal(enemy, damage, profile));
        this.watch.shatterMarks.add(new ShatterMark(freeze.enemy().position(), radius,
                this.clock.now(), freeze.kind()));
    }

    /** Where every enemy it holds frozen stands while {@code spec} has an Ice Wake; none without one. */
    List<Vec2> wakes(AerieSpec spec) {
        if (spec.ice() != IceRider.ICE_WAKE) {
            return List.of();
        }
        return this.watch.frozen.holding().stream().map(EnemyMob::position).toList();
    }

    /** How far an Ice Wake reaches round the ice, in pixels. */
    float wakeRadius() {
        return IceWakeMechanic.RADIUS_CELLS * this.site.cellPixels();
    }

    /** The ice that burst lately, for the shards the board draws. */
    List<ShatterMark> shatterMarks() {
        return List.copyOf(this.watch.shatterMarks);
    }

    /** A wave's end: it watches nothing. */
    void endFight() {
        this.watch = new Watch();
    }

    /** The freezes it watches and the bursts it left, which a wave's end replaces whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Watch {
        private final List<ShatterMark> shatterMarks = new ArrayList<>();
        private final FrozenLedger frozen = new FrozenLedger();
    }
}
