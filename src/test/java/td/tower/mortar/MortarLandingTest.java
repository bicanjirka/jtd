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
import td.stat.TowerFreeze;
import td.tower.ComposedTower;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.zone.Zone;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** What a shell's landing sets off past its blast: Fire for Effect's call, the aftershock, and how far Crack grows. */
class MortarLandingTest {

    private static final int SCALE = BoardFixtures.SCALE;
    /** Far enough out to be past the minimum range and still in range. */
    private static final int OUT = 3 * SCALE;
    /** Long enough for a shell to land and its call or aftershock to follow, shorter than a reload. */
    private static final int WATCH_TICKS = 60;

    private static final UpgradeNode FLARE = UpgradeNode.of("test.flare", "Flare", 1).inTier(1);
    private static final UpgradeNode NAPALM = UpgradeNode.of("test.napalm", "Napalm", 1).inTier(1);
    private static final UpgradeNode FIRE_FOR_EFFECT = UpgradeNode.of("test.fire_for_effect", "Fire for Effect", 1)
            .inTier(1);
    private static final UpgradeNode AFTERSHOCK = UpgradeNode.of("test.aftershock", "Aftershock", 1).inTier(1);
    private static final UpgradeNode DEEP_CRACK = UpgradeNode.of("test.deep_crack", "Deep Crack", 1).inTier(1);
    private static final UpgradeNode DOUBLE_CRACK = UpgradeNode.of("test.double_crack", "Double Crack", 1).inTier(1);
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open(), UpgradeTier.gated(60));
    private static final MechanicCatalogue<MortarMechanic> MECHANICS = MechanicCatalogue.of(
            entry(FLARE.id(), FlareMechanic::new),
            entry(NAPALM.id(), () -> new PayloadMechanic(ShellKind.NAPALM)),
            entry(FIRE_FOR_EFFECT.id(), FireForEffectMechanic::new),
            entry(AFTERSHOCK.id(), AftershockMechanic::new),
            entry(DEEP_CRACK.id(), DeepCrackMechanic::new),
            entry(DOUBLE_CRACK.id(), DoubleCrackMechanic::new));
    /** A Flare at the front, then shells a call would take, then the Flare behind them. */
    private static final ShellKind[] FLARE_FIRST = {ShellKind.FLARE, ShellKind.HEAVY, ShellKind.NORMAL, ShellKind.HEAVY,
            ShellKind.FLARE};

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private int tick = 1;
    private int launches;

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
            int before = this.world.projectiles().getProjectiles().size();
            tower.doTick(this.tick);
            this.launches += this.world.projectiles().getProjectiles().size() - before;
        }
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

        assertThat(this.launches).isEqualTo(1 + FireForEffectMechanic.CALLED_SHELLS);
    }

    @Test
    void aFlareThatLandsWhileItsMortarIsFrozenCallsOnlyOnceItThaws() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(FLARE_FIRST), FLARE, FIRE_FOR_EFFECT);
        this.fireOnceAndClearTheBoard(tower);
        int thaws = this.tick + WATCH_TICKS;
        this.world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, this.tick, thaws));

        this.play(tower, thaws - this.tick);
        int launchedFrozen = this.launches;
        this.play(tower, WATCH_TICKS);

        assertThat(launchedFrozen).isEqualTo(1);
        assertThat(this.launches).isEqualTo(1 + FireForEffectMechanic.CALLED_SHELLS);
    }

    @Test
    void calledShellsLeaveTheMagazineFrontFirstAndCostNoReload() {
        ComposedTower<MortarTower> calling = this.loaded(List.of(FLARE_FIRST), FLARE, FIRE_FOR_EFFECT);
        this.fireOnceAndClearTheBoard(calling);
        this.play(calling, WATCH_TICKS);
        MortarLandingTest alone = new MortarLandingTest();
        ComposedTower<MortarTower> plain = alone.loaded(List.of(FLARE_FIRST), FLARE);
        alone.fireOnceAndClearTheBoard(plain);
        alone.play(plain, WATCH_TICKS);

        assertThat(this.launches).isEqualTo(1 + FireForEffectMechanic.CALLED_SHELLS);
        assertThat(calling.kind().magazine().front()).isEqualTo(FLARE_FIRST[1 + FireForEffectMechanic.CALLED_SHELLS]);
        assertThat(calling.kind().getCoolDownFraction()).isPositive()
                .isCloseTo(plain.kind().getCoolDownFraction(), within(1e-6f));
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

        this.play(tower, AftershockMechanic.DELAY_TICKS);

        assertThat(target.hits()).hasSize(2);
        assertThat(target.hits().get(1).amount())
                .isEqualTo(Math.round(target.hits().getFirst().amount() * AftershockMechanic.SHARE));
        assertThat(target.effectStacks(EffectKind.CRACKED)).isEqualTo(cracked);
        assertThat(this.world.zones().zones()).isEqualTo(ground);
    }

    @ParameterizedTest
    @EnumSource(value = ShellKind.class, names = {"HEAVY", "NAPALM"})
    void aHeavyOrPayloadShellHasNoAftershock(ShellKind kind) {
        ComposedTower<MortarTower> tower = this.loaded(List.of(kind), NAPALM, AFTERSHOCK);
        FakeEnemyMob target = this.enemyBeside(tower);
        while (target.hits().isEmpty() && this.tick < 200) {
            this.play(tower, 1);
        }

        this.play(tower, 2 * AftershockMechanic.DELAY_TICKS);

        assertThat(target.hits()).hasSize(1);
    }

    @Test
    void crackGrowsAsMuchWhicheverOfDeepAndDoubleCrackWasOwnedFirst() {
        int deepFirst = this.cracksLandedBy(DEEP_CRACK, DOUBLE_CRACK);
        int doubleFirst = new MortarLandingTest().cracksLandedBy(DOUBLE_CRACK, DEEP_CRACK);

        assertThat(deepFirst).isEqualTo(doubleFirst)
                .isEqualTo(MortarSpec.DEEP_CRACK_STACKS * DoubleCrackMechanic.FACTOR);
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
