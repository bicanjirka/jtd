package td.tower.aerie;

import td.damage.Damage;
import td.effect.Effect;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.IceLedger;
import td.tower.ShatterBurst;
import td.tower.ShatterMark;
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
    private final EnemyRegistry enemies;
    private final TowerHits hits;
    private final ShatterBurst shatter;
    private IceLedger<Missile> frozen = new IceLedger<>();

    AerieIce(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerHits hits) {
        this.site = site;
        this.enemies = enemies;
        this.hits = hits;
        this.shatter = new ShatterBurst(site, clock, enemies, hits);
    }

    /** The missile that froze: its kind, and the stats it was fired with. */
    private record Missile(MissileKind kind, TowerStats stats) {
    }

    /** Lets go of the bursts the board no longer draws at {@code gameTime}. */
    void forget(int gameTime) {
        this.shatter.forget(gameTime);
    }

    /**
     * A missile of {@code kind} fired with {@code stats} just landed on {@code target}, which was in {@code iceBefore}:
     * watches the freeze, and answers whether it is a new one.
     */
    boolean froze(EnemyMob target, MissileKind kind, TowerStats stats, Optional<IceKind> iceBefore) {
        return this.frozen.froze(target, kind.ice(), iceBefore, new Missile(kind, stats));
    }

    /** The freezes that ended: a Shatter bursts; an Ice Wake chills round the rest. */
    void settle(AerieSpec spec) {
        for (IceLedger.Freeze<Missile> freeze : this.frozen.settle()) {
            if (spec.ice() == IceRider.SHATTER) {
                this.shatter(freeze);
            }
        }
        if (spec.ice() == IceRider.ICE_WAKE) {
            float radius = this.wakeRadius();
            // One in the wake of several freezes is chilled once a turn: the same chill again changes nothing, and
            // each would work its stats out anew.
            List<EnemyMob> chilled = new ArrayList<>();
            for (EnemyMob held : this.frozen.holding()) {
                for (EnemyMob passing : InRangeTargetQuery.around(held, radius).matching(this.enemies)) {
                    if (!chilled.contains(passing)) {
                        chilled.add(passing);
                        this.hits.apply(passing, sink -> Effect.chill(IceWakeMechanic.CHILL,
                                IceWakeMechanic.CHILL_TICKS, sink));
                    }
                }
            }
        }
    }

    /**
     * The ice bursts: every other enemy close by takes the Shatter's own damage, flat from the freeze's stats, as the
     * missile that froze it. What the missile dealt never reaches it.
     */
    private void shatter(IceLedger.Freeze<Missile> freeze) {
        TowerStats stats = freeze.made().stats();
        Damage damage = Damage.magic(Math.round(stats.value(TowerStat.SHATTER_DAMAGE)));
        this.shatter.burst(freeze.enemy(), freeze.ice(), damage,
                freeze.made().kind().profileOf(stats, HitAdjustment.none()), ShatterMechanic.RADIUS_CELLS);
    }

    /**
     * Where every enemy it holds frozen stands, in the ice it wears, while {@code spec} has an Ice Wake; none without
     * one. A stronger ice landing on a freeze turns it, so the wake asks the enemy rather than the hit that froze it.
     */
    List<IceWakeMark> wakes(AerieSpec spec) {
        if (spec.ice() != IceRider.ICE_WAKE) {
            return List.of();
        }
        return this.frozen.holding().stream()
                .flatMap(enemy -> IceLedger.iceOn(enemy).map(ice -> new IceWakeMark(enemy.position(), ice)).stream())
                .toList();
    }

    /** How far an Ice Wake reaches round the ice, in pixels. */
    float wakeRadius() {
        return IceWakeMechanic.RADIUS_CELLS * this.site.cellPixels();
    }

    /** The ice that burst lately, for the shards the board draws. */
    List<ShatterMark> shatterMarks() {
        return this.shatter.marks();
    }

    /** A wave's end: it watches nothing, and no burst is left to draw. */
    void endFight() {
        this.frozen = new IceLedger<>();
        this.shatter.endFight();
    }
}
