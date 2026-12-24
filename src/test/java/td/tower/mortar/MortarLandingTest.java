package td.tower.mortar;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.MagazineFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.projectile.CannonballProjectile;
import td.projectile.Projectile;
import td.projectile.ShellLook;
import td.stat.TowerFreeze;
import td.tower.ComposedTower;
import td.tower.TowerModifiers;
import td.tower.TowerTally;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.zone.Zone;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/**
 * What a shell's landing sets off past its blast: Fire for Effect's call, the aftershock, how far Crack grows, and what
 * a wave's end drops of them.
 */
class MortarLandingTest {

    private static final int SCALE = BoardFixtures.SCALE;
    /** Far enough out to be past the minimum range and still in range. */
    private static final int OUT = 3 * SCALE;
    /** Long enough for a shell to land and its call or aftershock to follow, shorter than a reload. */
    private static final int WATCH_TICKS = 60;
    /** Attack speed enough for a second shell to leave before the first lands. */
    private static final float RELOADS_BEFORE_A_SHELL_LANDS = 19f;

    private static final UpgradeNode FLARE = UpgradeNode.of("test.flare", "Flare", 1).inTier(1);
    private static final UpgradeNode NAPALM = UpgradeNode.of("test.napalm", "Napalm", 1).inTier(1);
    private static final UpgradeNode FIRE_FOR_EFFECT = UpgradeNode.of("test.fire_for_effect", "Fire for Effect", 1)
            .inTier(1);
    private static final UpgradeNode AFTERSHOCK = UpgradeNode.of("test.aftershock", "Aftershock", 1).inTier(1);
    private static final UpgradeNode HEAVY_SHOCK = UpgradeNode.of("test.heavy_shock", "Heavy Shock", 1).inTier(1);
    private static final UpgradeNode DEEP_CRACK = UpgradeNode.of("test.deep_crack", "Deep Crack", 1).inTier(1);
    private static final UpgradeNode DOUBLE_CRACK = UpgradeNode.of("test.double_crack", "Double Crack", 1).inTier(1);
    private static final UpgradeNode BARRAGE = UpgradeNode.of("test.barrage", "Barrage", 1).inTier(1);
    private static final int CALLED_SHELLS = 2;
    private static final float AFTERSHOCK_SHARE = 0.4f;
    private static final int AFTERSHOCK_TICKS = AftershockMechanic.DELAY_TICKS;
    private static final int DEEP_CRACK_STACKS = 3;
    private static final int CRACK_TIMES = 2;
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open(), UpgradeTier.gated(60));
    private static final MechanicCatalogue<MortarMechanic> MECHANICS = MechanicCatalogue.of(
            entry(FLARE.id(), FlareMechanic::new),
            entry(NAPALM.id(), () -> new PayloadMechanic(ShellKind.NAPALM)),
            entry(FIRE_FOR_EFFECT.id(), () -> new FireForEffectMechanic(CALLED_SHELLS)),
            entry(AFTERSHOCK.id(), () -> AftershockMechanic.ofLightShells(AFTERSHOCK_SHARE)),
            entry(HEAVY_SHOCK.id(), () -> AftershockMechanic.ofHeavies(AFTERSHOCK_SHARE)),
            entry(DEEP_CRACK.id(), () -> new DeepCrackMechanic(DEEP_CRACK_STACKS, CRACK_TIMES)),
            entry(DOUBLE_CRACK.id(), () -> new DoubleCrackMechanic(CRACK_TIMES, DEEP_CRACK_STACKS)),
            entry(BARRAGE.id(), BarrageMechanic::new));
    /** A Flare at the front, then shells a call would take, then the Flare behind them. */
    private static final ShellKind[] FLARE_FIRST = {ShellKind.FLARE, ShellKind.HEAVY, ShellKind.NORMAL, ShellKind.HEAVY,
            ShellKind.FLARE};

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private int tick = 1;
    private int launches;
    /** The tick each shell left on, and how it looked, in the order they left. */
    private final List<Integer> launchTicks = new ArrayList<>();
    private final List<ShellLook> launchLooks = new ArrayList<>();

    /** A Mortar owning {@code nodes}, bought in that order, whose magazine starts with {@code front}. */
    private ComposedTower<MortarTower> loaded(List<ShellKind> front, UpgradeNode... nodes) {
        ComposedTower<MortarTower> tower = TowerFixtures.mortarOwning(this.world, 3, 3,
                UpgradeTree.of(TIERS, List.of(nodes), List.of()), MECHANICS);
        MortarTower.loadMagazine(tower, MagazineFixtures.frontedBy(front.toArray(ShellKind[]::new)));
        return tower;
    }

    private FakeEnemyMob enemyBeside(ComposedTower<MortarTower> tower) {
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX() + OUT, tower.getY());
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        return enemy;
    }

    /** Ticks the tower and what it fired, each on one clock, for {@code ticks}; counts the shells it launches. */
    private void play(ComposedTower<MortarTower> tower, int ticks) {
        for (int end = this.tick + ticks; this.tick < end; this.tick++) {
            this.world.projectiles().doTick(this.tick);
            tower.beginTick(this.tick);
            this.turn(tower);
        }
    }

    /** The tower's turn at the tick now, counting and noting the shells it launches. */
    private void turn(ComposedTower<MortarTower> tower) {
        List<Projectile> flying = this.world.projectiles().getProjectiles();
        int before = flying.size();
        tower.doTick(this.tick);
        for (Projectile shell : flying.subList(before, flying.size())) {
            this.launches++;
            this.launchTicks.add(this.tick);
            this.launchLooks.add(((CannonballProjectile) shell).look());
        }
    }

    /** Ticks until the shell it fired lands on {@code target}, leaving the tower's turn of that tick untaken. */
    private void playUntilItLandsOn(ComposedTower<MortarTower> tower, FakeEnemyMob target) {
        for (; this.tick < 200; this.tick++) {
            this.world.projectiles().doTick(this.tick);
            if (!target.hits().isEmpty()) {
                return;
            }
            tower.beginTick(this.tick);
            this.turn(tower);
        }
    }

    private void freeze(ComposedTower<MortarTower> tower, int thaws) {
        this.world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, this.tick, thaws));
    }

    /** Ticks until the tower fires once, at the enemy beside it, which then goes, leaving it nothing to aim at. */
    private void fireOnceAndClearTheBoard(ComposedTower<MortarTower> tower) {
        this.enemyBeside(tower);
        while (this.launches == 0 && this.tick < 200) {
            this.play(tower, 1);
        }
        this.world.enemies().setEnemies(new EnemyMob[]{});
    }

    @Test
    void aLandingFlareCallsTheNextShellsAndACalledFlareCallsNothing() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.FLARE, ShellKind.FLARE, ShellKind.FLARE,
                ShellKind.FLARE, ShellKind.FLARE), FLARE, FIRE_FOR_EFFECT);

        this.fireOnceAndClearTheBoard(tower);
        this.play(tower, 3 * WATCH_TICKS);

        assertThat(this.launches).isEqualTo(1 + CALLED_SHELLS);
    }

    @Test
    void aFlareThatLandsWhileItsMortarIsFrozenCallsOnlyOnceItThaws() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(FLARE_FIRST), FLARE, FIRE_FOR_EFFECT);
        this.fireOnceAndClearTheBoard(tower);
        int thaws = this.tick + WATCH_TICKS;
        this.freeze(tower, thaws);

        this.play(tower, thaws - this.tick);
        int launchedFrozen = this.launches;
        this.play(tower, WATCH_TICKS);

        assertThat(launchedFrozen).isEqualTo(1);
        assertThat(this.launches).isEqualTo(1 + CALLED_SHELLS);
    }

    @Test
    void calledShellsLeaveTheMagazineFrontFirstAndCostNoReload() {
        ComposedTower<MortarTower> calling = this.loaded(List.of(FLARE_FIRST), FLARE, FIRE_FOR_EFFECT);
        this.fireOnceAndClearTheBoard(calling);
        List<ShellKind> held = calling.kind().scene().magazine().shells();
        this.play(calling, WATCH_TICKS);
        MortarLandingTest alone = new MortarLandingTest();
        ComposedTower<MortarTower> plain = alone.loaded(List.of(FLARE_FIRST), FLARE);
        alone.fireOnceAndClearTheBoard(plain);
        alone.play(plain, WATCH_TICKS);
        List<ShellLook> called = this.launchLooks.subList(1, this.launchLooks.size());
        List<ShellKind> leftBehind = held.stream().skip(called.size()).toList();

        assertThat(this.launches).isEqualTo(1 + CALLED_SHELLS);
        assertThat(called).isEqualTo(held.stream().limit(called.size()).map(ShellKind::look).toList());
        assertThat(calling.kind().scene().magazine().front(leftBehind.size())).isEqualTo(leftBehind);
        assertThat(calling.kind().scene().getCoolDownFraction()).isPositive()
                .isCloseTo(plain.kind().scene().getCoolDownFraction(), within(1e-6f));
    }

    @Test
    void calledShellsLeaveABarragesGapApartAndASecondFlaresCallQueuesBehindTheFirst() {
        MortarLandingTest volley = new MortarLandingTest();
        ComposedTower<MortarTower> barrage = volley.loaded(List.of(ShellKind.NORMAL), BARRAGE);
        volley.enemyBeside(barrage);
        while (volley.launches < 2 && volley.tick < 200) {
            volley.play(barrage, 1);
        }
        int barrageGap = volley.launchTicks.get(1) - volley.launchTicks.get(0);
        ComposedTower<MortarTower> calling = TowerFixtures.buffed(this.loaded(List.of(ShellKind.FLARE, ShellKind.FLARE),
                FLARE, FIRE_FOR_EFFECT), this.world, TowerModifiers.attackSpeed(RELOADS_BEFORE_A_SHELL_LANDS));
        this.enemyBeside(calling);
        while (this.launches < 2 && this.tick < 200) {
            this.play(calling, 1);
        }
        this.world.enemies().setEnemies(new EnemyMob[]{});

        this.play(calling, 3 * WATCH_TICKS);

        List<Integer> called = this.launchTicks.subList(2, this.launchTicks.size());
        assertThat(called).hasSize(2 * CALLED_SHELLS);
        for (int i = 1; i < called.size(); i++) {
            assertThat(called.get(i) - called.get(i - 1)).isEqualTo(barrageGap);
        }
    }

    @Test
    void anAftershockDealsItsShareOfTheShellsHitAndLeavesNoCrackAndNoGround() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.FLARE), FLARE, AFTERSHOCK, DEEP_CRACK);
        FakeEnemyMob target = this.enemyBeside(tower);
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }
        int cracked = target.effectStacks(EffectKind.CRACKED);
        List<Zone> ground = List.copyOf(this.world.zones().zones());

        this.play(tower, AFTERSHOCK_TICKS);

        assertThat(target.hits()).hasSize(2);
        assertThat(target.hits().get(1).amount())
                .isEqualTo(Math.round(target.hits().getFirst().amount() * AFTERSHOCK_SHARE));
        assertThat(target.effectStacks(EffectKind.CRACKED)).isEqualTo(cracked);
        assertThat(this.world.zones().zones()).isEqualTo(ground);
    }

    @Test
    void everyHitOfOneShellIsOneBlastAndItsAftershockIsAnother() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL), AFTERSHOCK);
        FakeEnemyMob target = this.enemyBeside(tower);
        FakeEnemyMob beside = FakeEnemyMob.at(target.getX() + 1, target.getY());
        this.world.enemies().setEnemies(new EnemyMob[]{target, beside});
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }
        long byTheShell = tower.getDamageDealt();

        this.play(tower, AFTERSHOCK_TICKS);

        TowerTally tally = tower.record().tally();
        assertThat(target.hits()).hasSize(2);
        assertThat(tally.damageDealt()).isGreaterThan(byTheShell);
        assertThat(tally.bests().blast()).isEqualTo(byTheShell);
        assertThat(tally.bests().blastCaught()).isEqualTo(2);
    }

    @Test
    void anAftershockAlreadyDueLandsWhileItsMortarIsFrozen() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL), AFTERSHOCK);
        FakeEnemyMob target = this.enemyBeside(tower);
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }
        this.freeze(tower, this.tick + 2 * AFTERSHOCK_TICKS);

        this.play(tower, AFTERSHOCK_TICKS);

        assertThat(target.hits()).hasSize(2);
    }

    @Test
    void aWavesEndDropsTheAftershockStillToCome() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL), AFTERSHOCK);
        FakeEnemyMob target = this.enemyBeside(tower);
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }
        this.freeze(tower, this.tick + 2 * AFTERSHOCK_TICKS);

        tower.endWave();
        this.play(tower, 2 * AFTERSHOCK_TICKS);

        assertThat(target.hits()).hasSize(1);
    }

    @Test
    void aWavesEndDropsTheCallOfAFlareThatLandedBeforeItsMortarsTurn() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(FLARE_FIRST), FLARE, FIRE_FOR_EFFECT);
        FakeEnemyMob target = this.enemyBeside(tower);
        this.playUntilItLandsOn(tower, target);
        this.world.enemies().setEnemies(new EnemyMob[]{});

        tower.endWave();
        this.tick++;
        this.play(tower, 2 * WATCH_TICKS);

        assertThat(this.launches).isEqualTo(1);
    }

    @Test
    void aWavesEndDropsTheCalledShellsStillToFire() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(FLARE_FIRST), FLARE, FIRE_FOR_EFFECT);
        this.fireOnceAndClearTheBoard(tower);
        while (this.launches < 2 && this.tick < 200) {
            this.play(tower, 1);
        }

        tower.endWave();
        this.play(tower, 2 * WATCH_TICKS);

        assertThat(this.launches).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(value = ShellKind.class, names = {"HEAVY", "NAPALM"})
    void aHeavyOrPayloadShellHasNoAftershock(ShellKind kind) {
        ComposedTower<MortarTower> tower = this.loaded(List.of(kind), NAPALM, AFTERSHOCK);
        FakeEnemyMob target = this.enemyBeside(tower);
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }

        this.play(tower, 2 * AFTERSHOCK_TICKS);

        assertThat(target.hits()).hasSize(1);
    }

    @Test
    void anAftershockOfHeaviesFollowsAHeavyForItsShare() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.HEAVY), HEAVY_SHOCK);
        FakeEnemyMob target = this.enemyBeside(tower);
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }

        this.play(tower, AFTERSHOCK_TICKS);

        assertThat(target.hits()).hasSize(2);
        assertThat(target.hits().get(1).amount())
                .isEqualTo(Math.round(target.hits().getFirst().amount() * AFTERSHOCK_SHARE));
    }

    @ParameterizedTest
    @EnumSource(value = ShellKind.class, names = {"NORMAL", "NAPALM"})
    void anAftershockOfHeaviesFollowsNoOtherShell(ShellKind kind) {
        ComposedTower<MortarTower> tower = this.loaded(List.of(kind), NAPALM, HEAVY_SHOCK);
        FakeEnemyMob target = this.enemyBeside(tower);
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }

        this.play(tower, 2 * AFTERSHOCK_TICKS);

        assertThat(target.hits()).hasSize(1);
    }

    @Test
    void crackGrowsAsMuchWhicheverOfDeepAndDoubleCrackWasOwnedFirst() {
        int deepFirst = this.cracksLandedBy(DEEP_CRACK, DOUBLE_CRACK);
        int doubleFirst = new MortarLandingTest().cracksLandedBy(DOUBLE_CRACK, DEEP_CRACK);

        assertThat(deepFirst).isEqualTo(doubleFirst)
                .isEqualTo(DEEP_CRACK_STACKS * CRACK_TIMES);
    }

    /** The stacks of Crack one Normal shell of a Mortar owning {@code nodes}, in that order, leaves on its target. */
    private int cracksLandedBy(UpgradeNode... nodes) {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL), nodes);
        FakeEnemyMob target = this.enemyBeside(tower);
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }
        return target.effectStacks(EffectKind.CRACKED);
    }
}
