package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.StatModifiers;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitBonus;
import td.tower.proc.HitScaling;
import td.tower.sniper.AimFocus;
import td.tower.sniper.Bullet;
import td.tower.sniper.SniperTower;
import td.tower.upgrade.UpgradeNode;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * How the Sniper shoots and what its own mechanics do on the board. What a node adds is the node's
 * data; its pieces are tested in {@code td.tower.proc} and its mechanics in {@code td.tower.sniper}.
 */
class SniperTowerTest {

    private static final int FLIGHT_WINDOW_TICKS = 5;

    private final GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
    private int clock;

    /** A node that builds Steady Aim's stacks and gives a bonus that grows with them. */
    private static final UpgradeNode FOCUS = UpgradeNode.of("test.focus", "Focus", 1)
            .withModifiers(TowerModifiers.aimStacks(5).plus(TowerModifiers.aimStacksPerShot(1)))
            .withHitBonus(HitBonus.per(new HitScaling.PerFocus(TowerTerm.STEADY_AIM, 0), HitAdjustment.critChance(0.02f)));
    /** A second bonus that grows with the stacks, which makes a full focus keen. */
    private static final UpgradeNode SHARPER_FOCUS = UpgradeNode.of("test.sharper_focus", "Sharper Focus", 1)
            .withHitBonus(HitBonus.per(new HitScaling.PerFocus(TowerTerm.STEADY_AIM, 0), HitAdjustment.critChance(0.03f)));

    private ComposedTower<SniperTower> sniperBuying(UpgradeNode... nodes) {
        return TowerFixtures.sniperBuying(this.world, 3, 3, nodes);
    }

    private FakeEnemyMob onlyTarget() {
        FakeEnemyMob target = FakeEnemyMob.at(140, 112);
        this.world.enemies().setEnemies(new EnemyMob[]{target});
        return target;
    }

    private void tick(ComposedTower<SniperTower> tower) {
        this.clock++;
        tower.beginTick(this.clock);
        tower.doTick(this.clock);
    }

    /** Fires at tick 1 and ticks on until the bullet has landed, well inside one reload. */
    private static void landFirstShot(ComposedTower<SniperTower> tower) {
        for (int tick = 1; tick <= FLIGHT_WINDOW_TICKS; tick++) {
            tower.doTick(tick);
        }
    }

    private void fireShots(ComposedTower<SniperTower> tower, FakeEnemyMob target, int shots) {
        while (target.hits().size() < shots) {
            this.tick(tower);
        }
    }

    private static List<Float> critChances(FakeEnemyMob target) {
        return target.attackers().stream().map(AttackProfile::critChance).toList();
    }

    @Test
    void theLastShotRecordsWhetherItWasACriticalHit() {
        GameWorld alwaysCrits = WorldFixtures.newWorldOnBoard(() -> 0.0, BoardFixtures.SCALE, 20, 20);
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(alwaysCrits, 3, 3);
        FakeEnemyMob target = FakeEnemyMob.at(140, 112);
        target.landEveryHitCritical();
        alwaysCrits.enemies().setEnemies(new EnemyMob[]{target});

        landFirstShot(tower);

        assertThat(tower.kind().lastShot()).hasValueSatisfying(shot -> assertThat(shot.critical()).isTrue());
        assertThat(target.attackers().getFirst().critChance()).isEqualTo(tower.parts().published().stats().critChance());
    }

    @Test
    void aWaveStartsWithTheRifleReadyAndNothingOfTheLastWaveInFlight() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 3, 3);
        this.onlyTarget();
        tower.doTick(1);
        tower.readyForWave();
        FakeEnemyMob next = this.onlyTarget();

        tower.doTick(2);

        assertThat(tower.kind().bulletsInFlight()).extracting(Bullet::target).containsExactly(next);
    }

    @Test
    void aShotLandsOnlyWhenItsBulletArrives() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 3, 3);
        FakeEnemyMob target = this.onlyTarget();

        tower.doTick(1);
        int landsAt = tower.kind().bulletsInFlight().getFirst().landsAt();
        for (int tick = 2; tick < landsAt; tick++) {
            tower.doTick(tick);
        }
        List<Damage> beforeArrival = target.hits();
        tower.doTick(landsAt);

        assertThat(landsAt).isGreaterThan(2);
        assertThat(beforeArrival).isEmpty();
        assertThat(target.hits()).hasSize(1);
        assertThat(tower.kind().bulletsInFlight()).isEmpty();
    }

    @Test
    void itShootsAnEnemyBehindItOnlyOnceItsBarrelHasTurnedToIt() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 3, 3);
        this.world.enemies().setEnemies(new EnemyMob[]{FakeEnemyMob.at(80, 112)});

        tower.doTick(1);
        boolean firedAtOnce = !tower.kind().bulletsInFlight().isEmpty();
        int tick = 1;
        while (tower.kind().bulletsInFlight().isEmpty() && tick < 100) {
            tower.doTick(++tick);
        }

        assertThat(firedAtOnce).isFalse();
        assertThat(tower.kind().bulletsInFlight()).hasSize(1);
        assertThat(Math.cos(tower.kind().getTurretAim().currentRadians())).isLessThan(-0.99);
    }

    @Test
    void aBulletLandsWithTheStatsItWasFiredWithThoughTheChargeItSpentIsGone() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 3, 3);
        FakeEnemyMob target = this.onlyTarget();
        float times = 3f;
        tower.parts().statuses().grant(TowerStatus.nextShots(TowerTerm.HASTE, 1, TowerModifiers.damageTimes(times)));
        int charged = tower.parts().published().stats().damage();

        landFirstShot(tower);

        assertThat(tower.parts().published().stats().damage()).isLessThan(charged);
        assertThat(target.onlyHitAmount()).isEqualTo(charged);
    }

    @Test
    void aBulletWhoseTargetDiesOnTheWayIsLost() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 3, 3);
        FakeEnemyMob target = this.onlyTarget();

        tower.doTick(1);
        target.invalidate();
        landFirstShot(tower);

        assertThat(target.hits()).isEmpty();
        assertThat(tower.kind().bulletsInFlight()).isEmpty();
    }

    @Test
    void aSteadyAimStackRaisesTheNextShotsCritChance() {
        ComposedTower<SniperTower> tower = this.sniperBuying(FOCUS);
        FakeEnemyMob target = this.onlyTarget();

        this.fireShots(tower, target, 2);

        assertThat(critChances(target).get(1)).isGreaterThan(critChances(target).get(0));
    }

    @Test
    void anIdleSnipersSteadyAimFadesOnceItHasHadNoTargetForAStacksTime() {
        ComposedTower<SniperTower> tower = this.sniperBuying(FOCUS);
        FakeEnemyMob target = this.onlyTarget();
        this.fireShots(tower, target, 2);
        this.world.enemies().setEnemies(new EnemyMob[]{});
        int built = tower.kind().steadyAimStacks();

        for (int i = 0; i < AimFocus.STACK_TICKS; i++) {
            this.tick(tower);
        }

        assertThat(built).isPositive();
        assertThat(tower.kind().steadyAimStacks()).isEqualTo(built - 1);
    }

    @Test
    void steadyAimBuildsAsManyStacksAsItsAimStacksAllow() {
        ComposedTower<SniperTower> tower = TowerFixtures.buffed(TowerFixtures.sniper(this.world, 3, 3), this.world,
                TowerModifiers.aimStacks(2).plus(TowerModifiers.aimStacksPerShot(1)));
        FakeEnemyMob target = this.onlyTarget();

        this.fireShots(tower, target, 8);

        int cap = Math.round(tower.parts().published().stats().value(TowerStat.AIM_STACKS));
        assertThat(cap).isGreaterThan(1);
        assertThat(tower.kind().steadyAimStacks()).isEqualTo(cap);
    }

    @Test
    void aFocusIsKeenOnlyOnceItIsFullAndOnlyWhileAHitBonusGrowsWithIt() {
        ComposedTower<SniperTower> plain = this.sniperBuying(FOCUS);
        ComposedTower<SniperTower> keen = this.sniperBuying(FOCUS, SHARPER_FOCUS);
        boolean keenBefore = keen.kind().keenAtFullFocus();

        this.fireShots(plain, this.onlyTarget(), 8);
        this.fireShots(keen, this.onlyTarget(), 8);

        assertThat(keenBefore).isFalse();
        assertThat(plain.kind().keenAtFullFocus()).isFalse();
        assertThat(keen.kind().keenAtFullFocus()).isTrue();
    }

    @Test
    void steadyAimShowsItsStacksInTheirPlacesAndTheTimeToItsNextFade() {
        ComposedTower<SniperTower> tower = this.sniperBuying(FOCUS);
        FakeEnemyMob target = this.onlyTarget();
        this.fireShots(tower, target, 3);

        HeldCount aim = tower.liveReadout().counts().stream().filter(count -> count.state().term() == TowerTerm.STEADY_AIM)
                .findFirst().orElseThrow();

        assertThat(aim.units()).hasSize(tower.kind().steadyAimStacks()).containsOnly(TowerTerm.STEADY_AIM);
        assertThat(aim.places()).isEqualTo(5);
        assertThat(aim.state().clockTicks()).isEqualTo(AimFocus.STACK_TICKS);
        assertThat(aim.state().remainingTicks().orElseThrow()).isLessThanOrEqualTo(AimFocus.STACK_TICKS);
    }

    @Test
    void aSniperWithoutTheFocusHoldsNoCount() {
        ComposedTower<SniperTower> tower = this.sniperBuying();

        assertThat(tower.liveReadout().counts()).isEmpty();
    }


    @Test
    void aShotGivenTheMagicCapabilityLandsAsMagicAndTheNextAsItWas() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 3, 3);
        FakeEnemyMob target = this.onlyTarget();
        tower.parts().statuses().grant(TowerStatus.nextShots(TowerTerm.SILVER_ROUND, 1, StatModifiers.none())
                .withCapability(TowerCapability.MAGIC_DAMAGE));

        this.fireShots(tower, target, 2);

        assertThat(target.hits()).extracting(Damage::type).containsExactly(DamageType.MAGIC, DamageType.PHYSICAL);
    }

    @Test
    void anEnemyUnderPriorityIsShotBeforeOneFurtherAlongThePath() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 3, 3);
        FakeEnemyMob furthest = FakeEnemyMob.at(140, 112).withProgression(900);
        FakeEnemyMob prioritised = FakeEnemyMob.at(140, 122).withProgression(10);
        prioritised.applyEffect(Effect.priority(100, DamageSink.none()));
        this.world.enemies().setEnemies(new EnemyMob[]{furthest, prioritised});

        landFirstShot(tower);

        assertThat(prioritised.hits()).hasSize(1);
        assertThat(furthest.hits()).isEmpty();
    }

    @Test
    void eachShotAddsAsManySteadyAimStacksAsItsStacksAShotAllow() {
        ComposedTower<SniperTower> tower = TowerFixtures.buffed(this.sniperBuying(FOCUS), this.world,
                TowerModifiers.aimStacksPerShot(1));
        FakeEnemyMob target = this.onlyTarget();

        this.fireShots(tower, target, 1);

        assertThat(tower.kind().steadyAimStacks()).isEqualTo(Math.round(tower.parts().published().stats().value(TowerStat.AIM_STACKS_PER_SHOT)));
    }
}
