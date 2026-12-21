package td.tower;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.damage.Delivery;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectDynamics;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.MagazineFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.projectile.CannonballProjectile;
import td.projectile.Projectile;
import td.projectile.ShellLook;
import td.stat.StatModifiers;
import td.tower.mortar.BarrageMechanic;
import td.tower.mortar.BlastMark;
import td.tower.mortar.CarpetBombingMechanic;
import td.tower.mortar.CoatedShellsMechanic;
import td.tower.mortar.ConcussionMechanic;
import td.tower.mortar.CrackingShellsMechanic;
import td.tower.mortar.DeepCrackMechanic;
import td.tower.mortar.FlareMechanic;
import td.tower.mortar.FusionMechanic;
import td.tower.mortar.LastingMixMechanic;
import td.tower.mortar.Magazine;
import td.tower.mortar.MortarMechanic;
import td.tower.mortar.MortarTower;
import td.tower.mortar.PayloadMechanic;
import td.tower.mortar.PredictiveFireMechanic;
import td.tower.mortar.ShellKind;
import td.tower.mortar.ShellProfile;
import td.tower.mortar.ShrapnelMechanic;
import td.tower.targeting.TargetPriority;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneKind;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

class MortarTowerTest {

    private static final int SCALE = BoardFixtures.SCALE;
    /** Far enough out to be past the minimum range and still in range. */
    private static final int OUT = 3 * SCALE;
    /** Longer than a barrel takes to turn all the way round, shorter than a reload. */
    private static final int TURN_TICKS = 20;

    private final GameWorld context = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private int tick = 1;

    private ComposedTower<MortarTower> towerAt(int cellX, int cellY) {
        return TowerFixtures.mortar(this.context, cellX, cellY);
    }

    private static final UpgradeNode PREDICTIVE_FIRE = UpgradeNode.of("test.predictive_fire", "Predictive Fire", 1)
            .withTargeting(TargetPriority.BIGGEST_GROUP_AHEAD);
    private static final UpgradeNode CONCUSSION = UpgradeNode.of("test.concussion", "Concussion", 1).inTier(1);
    private static final UpgradeNode SHRAPNEL = UpgradeNode.of("test.shrapnel", "Shrapnel", 1).inTier(1);
    private static final UpgradeNode NAPALM = UpgradeNode.of("test.napalm", "Napalm", 1).inTier(1);
    private static final UpgradeNode TAR_SHELL = UpgradeNode.of("test.tar_shell", "Tar Shell", 1).inTier(1);
    private static final UpgradeNode CRYO = UpgradeNode.of("test.cryo", "Cryo", 1).inTier(1);
    private static final UpgradeNode FLARE = UpgradeNode.of("test.flare", "Flare", 1).inTier(1);
    private static final UpgradeNode COATED_SHELLS = UpgradeNode.of("test.coated_shells", "Coated Shells", 1).inTier(2);
    private static final int DEEP_CRACK_STACKS = 3;
    private static final UpgradeNode DEEP_CRACK = UpgradeNode.of("test.deep_crack", "Deep Crack", 1).inTier(2);
    private static final UpgradeNode BARRAGE = UpgradeNode.of("test.barrage", "Barrage", 1).inTier(3);
    private static final UpgradeNode CARPET_BOMBING = UpgradeNode.of("test.carpet_bombing", "Carpet Bombing", 1)
            .inTier(3);
    private static final UpgradeNode FUSION = UpgradeNode.of("test.fusion", "Fusion", 1).inTier(3);
    private static final UpgradeNode LASTING_MIX = UpgradeNode.of("test.lasting_mix", "Lasting Mix", 1).inTier(3);
    /** Tier I opens a mechanic of its own, as a Mortar's does; no tier gives a bonus. */
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open(), UpgradeTier.gated(60).withMechanics(),
            UpgradeTier.gated(120), UpgradeTier.gated(200), UpgradeTier.gated(500));
    private static final MechanicCatalogue<MortarMechanic> MECHANICS = MechanicCatalogue.of(
            entry(PREDICTIVE_FIRE.id(), PredictiveFireMechanic::new),
            entry(UpgradeTree.tierNodeId(1), CrackingShellsMechanic::new),
            entry(CONCUSSION.id(), ConcussionMechanic::new),
            entry(SHRAPNEL.id(), ShrapnelMechanic::new),
            entry(NAPALM.id(), () -> new PayloadMechanic(ShellKind.NAPALM)),
            entry(TAR_SHELL.id(), () -> new PayloadMechanic(ShellKind.TAR)),
            entry(CRYO.id(), () -> new PayloadMechanic(ShellKind.CRYO)),
            entry(FLARE.id(), FlareMechanic::new),
            entry(BARRAGE.id(), BarrageMechanic::new),
            entry(CARPET_BOMBING.id(), CarpetBombingMechanic::new),
            entry(COATED_SHELLS.id(), CoatedShellsMechanic::new),
            entry(FUSION.id(), FusionMechanic::new),
            entry(LASTING_MIX.id(), LastingMixMechanic::new),
            entry(DEEP_CRACK.id(), () -> new DeepCrackMechanic(DEEP_CRACK_STACKS, 1)));

    /** A Mortar in {@code world} at cell {@code x}, {@code y} whose tree is {@code nodes}, every one bought. */
    private static ComposedTower<MortarTower> mortar(GameWorld world, int x, int y, UpgradeNode... nodes) {
        return TowerFixtures.mortarOwning(world, x, y, UpgradeTree.of(TIERS, List.of(nodes), List.of()), MECHANICS);
    }

    private ComposedTower<MortarTower> towerWith(UpgradeNode... nodes) {
        return mortar(this.context, 3, 3, nodes);
    }

    /** A Mortar owning {@code nodes} whose magazine starts with {@code front}. */
    private ComposedTower<MortarTower> loaded(List<ShellKind> front, UpgradeNode... nodes) {
        ComposedTower<MortarTower> tower = this.towerWith(nodes);
        MortarTower.loadMagazine(tower, MagazineFixtures.frontedBy(front.toArray(ShellKind[]::new)));
        return tower;
    }

    private FakeEnemyMob enemyAt(ComposedTower<MortarTower> tower, double dx, double dy) {
        return FakeEnemyMob.at(tower.getX() + dx, tower.getY() + dy);
    }

    /** Ticks until the tower fires, then flies the shell to where it lands. */
    private void landAShell(ComposedTower<MortarTower> tower) {
        this.fire(tower);
        TowerFixtures.flyProjectilesToCompletion(this.context);
    }

    /** Ticks until the tower fires; the shell it fired. */
    private Projectile fire(ComposedTower<MortarTower> tower) {
        for (int i = 0; i < 200 && this.context.projectiles().getProjectiles().isEmpty(); i++) {
            tower.doTick(this.tick++);
        }
        return this.context.projectiles().getProjectiles().getLast();
    }

    /** Ticks the tower until it has fired {@code count} times; the tick of each firing. */
    private List<Integer> ticksOfFirings(ComposedTower<MortarTower> tower, int count) {
        List<Integer> firedAt = new ArrayList<>();
        for (int i = 0; i < 400 && firedAt.size() < count; i++) {
            int before = this.context.projectiles().getProjectiles().size();
            tower.doTick(this.tick);
            if (this.context.projectiles().getProjectiles().size() > before) {
                firedAt.add(this.tick);
            }
            this.tick++;
        }
        return firedAt;
    }

    private List<ZoneKind> zoneKinds() {
        return this.context.zones().zones().stream().map(Zone::kind).toList();
    }

    private static int remainingTicksOf(FakeEnemyMob enemy, EffectKind kind) {
        return enemy.activeEffects().stream().filter(effect -> effect.kind() == kind).findFirst().orElseThrow()
                .remainingTicks();
    }

    @Test
    void aWaveStartsWithTheMortarReadyToFireThoughItFiredTheTickBefore() {
        ComposedTower<MortarTower> tower = this.towerAt(3, 3);
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, OUT, 0)});
        this.fire(tower);
        int firedBefore = this.context.projectiles().getProjectiles().size();
        tower.readyForWave();

        tower.doTick(this.tick++);

        assertThat(this.context.projectiles().getProjectiles()).hasSize(firedBefore + 1);
    }

    @Test
    void aShellLandsWithTheStatsItWasFiredWithThoughTheChargeItSpentIsGone() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL));
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});
        tower.parts().statuses().grant(TowerStatus.nextShots(TowerTerm.HASTE, 1, TowerModifiers.damageTimes(3f)));
        int charged = tower.parts().published().stats().damage();

        this.landAShell(tower);

        assertThat(tower.parts().published().stats().damage()).isLessThan(charged);
        assertThat(target.onlyHitAmount()).isEqualTo(charged);
    }

    @Test
    void firingLaunchesExactlyOneShellAtTheTarget() {
        ComposedTower<MortarTower> tower = this.towerAt(3, 3);
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, OUT, 0)});

        tower.doTick(1);

        assertThat(this.context.projectiles().getProjectiles()).hasSize(1);
    }

    @Test
    void aPriorityEnemyInRangeIsAimedAtBeforeTheOneFurthestAlongThePath() {
        ComposedTower<MortarTower> tower = this.towerAt(3, 3);
        FakeEnemyMob furthest = this.enemyAt(tower, 0, -OUT).withProgression(900);
        FakeEnemyMob prioritised = this.enemyAt(tower, 0, OUT).withProgression(10);
        prioritised.applyEffect(Effect.priority(100, DamageSink.none()));
        this.context.enemies().setEnemies(new EnemyMob[]{furthest, prioritised});

        this.landAShell(tower);

        assertThat(prioritised.hits()).isNotEmpty();
        assertThat(furthest.hits()).isEmpty();
    }

    @Test
    void aNormalShellIsSlowAndFliesAtItsOwnSpeed() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL));
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, OUT, 0)});
        tower.doTick(1);
        CannonballProjectile shell = (CannonballProjectile) this.context.projectiles().getProjectiles().getFirst();

        this.context.projectiles().doTick(2);

        assertThat(shell.getX() - tower.getX()).isCloseTo(MortarTower.SHELL_SPEED * SCALE / TickRate.TICKS_PER_SECOND,
                within(1e-4));
    }

    @Test
    void theBlastDealsFullDamageInItsCoreAndCracksPlatingWithoutSlowing() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL), DEEP_CRACK);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});

        this.landAShell(tower);

        assertThat(target.onlyHitAmount()).isEqualTo(tower.parts().published().stats().damage());
        assertThat(target.hits().getFirst().type()).isEqualTo(DamageType.PHYSICAL);
        assertThat(target.activeEffectKinds()).containsExactly(EffectKind.CRACKED);
    }

    @Test
    void aBareMortarCracksNothing() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL));
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});

        this.landAShell(tower);

        assertThat(target.hits()).isNotEmpty();
        assertThat(target.activeEffectKinds()).doesNotContain(EffectKind.CRACKED);
    }

    @Test
    void theBlastsEdgeDealsLessThanItsCoreAndNothingReachesPastIt() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL), DEEP_CRACK);
        float core = tower.parts().published().stats().value(TowerStat.AREA_RADIUS) * SCALE;
        float edge = tower.parts().published().stats().value(TowerStat.BLAST_EDGE) * SCALE;
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob atTheEdge = this.enemyAt(tower, OUT, (core + edge) / 2).hidden();
        FakeEnemyMob beyond = this.enemyAt(tower, OUT, edge + 2).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{target, atTheEdge, beyond});

        this.landAShell(tower);

        assertThat(atTheEdge.onlyHitAmount()).isPositive().isLessThan(target.onlyHitAmount());
        assertThat(atTheEdge.activeEffectKinds()).contains(EffectKind.CRACKED);
        assertThat(beyond.hits()).isEmpty();
    }

    @Test
    void aWiderCoreDealsFullDamageWhereTheEdgeDealtLess() {
        ComposedTower<MortarTower> plain = this.loaded(List.of(ShellKind.NORMAL));
        float core = plain.parts().published().stats().value(TowerStat.AREA_RADIUS) * SCALE;
        FakeEnemyMob besidePlain = this.enemyAt(plain, OUT, core + 4).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(plain, OUT, 0), besidePlain});
        this.landAShell(plain);
        ComposedTower<MortarTower> wide = TowerFixtures.buffed(this.loaded(List.of(ShellKind.NORMAL)), this.context,
                TowerModifiers.areaRadius(1f));
        FakeEnemyMob besideWide = this.enemyAt(wide, OUT, core + 4).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(wide, OUT, 0), besideWide});

        this.landAShell(wide);

        assertThat(besidePlain.onlyHitAmount()).isLessThan(plain.parts().published().stats().damage());
        assertThat(besideWide.onlyHitAmount()).isEqualTo(wide.parts().published().stats().damage());
    }

    @Test
    void aGhostIsNeverSelectedAsTheTargetButIsStillCaughtByTheBlast() {
        ComposedTower<MortarTower> tower = this.towerAt(3, 3);
        FakeEnemyMob normal = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob ghost = FakeEnemyMob.ghostAt(tower.getX() + OUT + 5, tower.getY());
        this.context.enemies().setEnemies(new EnemyMob[]{normal, ghost});

        this.landAShell(tower);

        assertThat(normal.hits()).hasSize(1);
        assertThat(ghost.hits()).hasSize(1);
    }

    @Test
    void noTargetInRangeFiresNoShell() {
        ComposedTower<MortarTower> tower = this.towerAt(3, 3);
        this.context.enemies().setEnemies(new EnemyMob[]{});

        tower.doTick(1);

        assertThat(this.context.projectiles().getProjectiles()).isEmpty();
    }

    @Test
    void anEnemyInsideTheMinimumRangeIsNeverShelled() {
        ComposedTower<MortarTower> tower = this.towerAt(3, 3);
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, SCALE, 0)});

        tower.doTick(1);

        assertThat(this.context.projectiles().getProjectiles()).isEmpty();
    }

    @Test
    void itShellsAnEnemyBehindItOnlyOnceItsBarrelHasTurnedToIt() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL));
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, -OUT, 0)});

        tower.doTick(1);
        boolean firedAtOnce = !this.context.projectiles().getProjectiles().isEmpty();
        for (int tick = 2; tick <= TURN_TICKS; tick++) {
            tower.doTick(tick);
        }

        assertThat(firedAtOnce).isFalse();
        assertThat(this.context.projectiles().getProjectiles()).hasSize(1);
    }

    @Test
    void aShellFliesAtItsTowersProjectileSpeedAndSize() {
        ComposedTower<MortarTower> plain = this.loaded(List.of(ShellKind.NORMAL));
        ComposedTower<MortarTower> tuned = TowerFixtures.buffed(this.towerAt(8, 3), this.context,
                TowerModifiers.projectileSpeed(0.5f).plus(TowerFixtures.flat(TowerStat.PROJECTILE_SIZE, 0.5f)));
        MortarTower.loadMagazine(tuned, MagazineFixtures.frontedBy(ShellKind.NORMAL));
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(plain, OUT, 0), this.enemyAt(tuned, OUT, 0)});

        plain.doTick(1);
        for (int tick = 1; tick <= TURN_TICKS; tick++) {
            tuned.doTick(tick);
        }

        CannonballProjectile slow = (CannonballProjectile) this.context.projectiles().getProjectiles().get(0);
        CannonballProjectile fast = (CannonballProjectile) this.context.projectiles().getProjectiles().get(1);
        assertThat(fast.stats().speed()).isGreaterThan(slow.stats().speed());
        assertThat(fast.stats().size()).isGreaterThan(slow.stats().size());
    }

    @Test
    void aMortarCanLoadEveryKindItDrawsAndANukeOnlyWhileItsHeaviesFuse() {
        ComposedTower<MortarTower> plain = TowerFixtures.mortar(this.context, 3, 3);
        ComposedTower<MortarTower> fusing = mortar(this.context, 6, 6, FUSION);

        List<ShellKind> drawn = plain.kind().scene().shellChances().entrySet().stream().filter(chance -> chance.getValue() > 0f)
                .map(Map.Entry::getKey).toList();

        assertThat(plain.kind().scene().loadableKinds()).containsExactlyElementsOf(drawn).doesNotContain(ShellKind.NUKE);
        assertThat(fusing.kind().scene().loadableKinds()).contains(ShellKind.NUKE);
    }

    @Test
    void aNewMortarLoadsTheSameMagazineAsEveryOther() {
        ComposedTower<MortarTower> one = this.towerAt(3, 3);
        ComposedTower<MortarTower> other = this.towerAt(9, 9);

        assertThat(one.kind().scene().magazine()).isEqualTo(other.kind().scene().magazine());
        assertThat(one.kind().scene().magazine().shells()).hasSize(Magazine.capacityFor(1));
    }

    @Test
    void aNukeAtTheFrontOfTheMagazineIsReportedLoaded() {
        ComposedTower<MortarTower> fronted = this.loaded(List.of(ShellKind.NUKE), FUSION);
        ComposedTower<MortarTower> behind = this.loaded(List.of(ShellKind.NORMAL, ShellKind.NUKE), FUSION);

        assertThat(fronted.kind().scene().nukeLoaded()).isTrue();
        assertThat(behind.kind().scene().nukeLoaded()).isFalse();
    }

    @Test
    void firingTakesTheFrontShellAndTheOthersMoveUpWithANewOneDrawnAtTheBack() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NORMAL, ShellKind.HEAVY, ShellKind.NORMAL));
        List<ShellKind> before = tower.kind().scene().magazine().shells();
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, OUT, 0)});

        CannonballProjectile shell = (CannonballProjectile) this.fire(tower);

        assertThat(shell.look()).isEqualTo(ShellLook.NORMAL);
        assertThat(tower.kind().scene().magazine().shells()).hasSize(Magazine.capacityFor(1))
                .startsWith(before.subList(1, Magazine.capacityFor(1)).toArray(ShellKind[]::new));
    }

    @Test
    void aShellItNoLongerOwnsLeavesTheMagazineAndTheOnesBehindMoveUp() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NAPALM, ShellKind.HEAVY), NAPALM);
        tower.doTick(this.tick++);
        boolean keptWhileOwned = tower.kind().scene().magazine().front() == ShellKind.NAPALM;

        tower.downgrade(NAPALM);
        tower.doTick(this.tick++);

        assertThat(keptWhileOwned).isTrue();
        assertThat(tower.kind().scene().magazine().front()).isEqualTo(ShellKind.HEAVY);
        assertThat(tower.kind().scene().magazine().shells()).hasSize(Magazine.capacityFor(1)).doesNotContain(ShellKind.NAPALM);
    }

    @Test
    void aHeavyShellHitsForANormalsDamageAndItsOwnInANormalBlastAndFliesSlower() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.HEAVY));
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});
        CannonballProjectile shell = (CannonballProjectile) this.fire(tower);
        float speed = shell.stats().speed();

        TowerFixtures.flyProjectilesToCompletion(this.context);

        assertThat(speed).isLessThan(MortarTower.SHELL_SPEED * SCALE / TickRate.TICKS_PER_SECOND);
        assertThat(target.onlyHitAmount()).isEqualTo(
                Math.round(tower.parts().published().stats().damage() + tower.parts().published().stats().value(TowerStat.HEAVY_DAMAGE)));
    }

    @Test
    void moreHeavyDamageMakesAHeavyHitHarder() {
        ComposedTower<MortarTower> plain = this.loaded(List.of(ShellKind.HEAVY));
        FakeEnemyMob plainTarget = this.enemyAt(plain, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{plainTarget});
        this.landAShell(plain);
        ComposedTower<MortarTower> charged = TowerFixtures.buffed(this.loaded(List.of(ShellKind.HEAVY)), this.context,
                TowerModifiers.heavyDamage(10f));
        FakeEnemyMob chargedTarget = this.enemyAt(charged, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{chargedTarget});

        this.landAShell(charged);

        assertThat(chargedTarget.onlyHitAmount()).isGreaterThan(plainTarget.onlyHitAmount());
    }

    @Test
    void normalDamageRaisesANormalShellAndAFlareAndNotAHeavy() {
        ComposedTower<MortarTower> tower = TowerFixtures.buffed(this.loaded(List.of(ShellKind.NORMAL, ShellKind.FLARE, ShellKind.HEAVY),
                FLARE), this.context, TowerModifiers.normalDamage(10f));
        FakeEnemyMob normalTarget = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{normalTarget});
        this.landAShell(tower);
        FakeEnemyMob flareTarget = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{flareTarget});
        this.landAShell(tower);
        FakeEnemyMob heavyTarget = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{heavyTarget});

        this.landAShell(tower);

        assertThat(normalTarget.onlyHitAmount()).isEqualTo(tower.parts().published().stats().damage() + DamageUnits.ofPoints(10f));
        assertThat(flareTarget.onlyHitAmount()).isEqualTo(normalTarget.onlyHitAmount());
        assertThat(heavyTarget.onlyHitAmount()).isEqualTo(
                Math.round(tower.parts().published().stats().damage() + tower.parts().published().stats().value(TowerStat.HEAVY_DAMAGE)));
    }

    @Test
    void heavyBlastWidensAHeavyShellsBlastAndNotANormals() {
        ComposedTower<MortarTower> tower = TowerFixtures.buffed(this.loaded(List.of(ShellKind.HEAVY, ShellKind.NORMAL)), this.context,
                TowerModifiers.heavyBlast(1f));
        float justPastTheEdge = tower.parts().published().stats().value(TowerStat.BLAST_EDGE) * SCALE + SCALE / 2f;
        FakeEnemyMob heavyCentre = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob pastAHeavysEdge = this.enemyAt(tower, OUT, justPastTheEdge).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{heavyCentre, pastAHeavysEdge});
        this.landAShell(tower);
        FakeEnemyMob normalCentre = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob pastANormalsEdge = this.enemyAt(tower, OUT, justPastTheEdge).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{normalCentre, pastANormalsEdge});

        this.landAShell(tower);

        assertThat(pastAHeavysEdge.hits()).hasSize(1);
        assertThat(pastANormalsEdge.hits()).isEmpty();
    }

    @Test
    void concussionDazesAHeavysCoreLongerThanItsEdgeAndANormalDazesNothing() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.HEAVY, ShellKind.NORMAL), CONCUSSION);
        float core = tower.parts().published().stats().value(TowerStat.AREA_RADIUS) * SCALE;
        float edge = tower.parts().published().stats().value(TowerStat.BLAST_EDGE) * SCALE;
        FakeEnemyMob centre = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob atTheEdge = this.enemyAt(tower, OUT, (core + edge) / 2).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{centre, atTheEdge});
        this.landAShell(tower);
        int centreDaze = remainingTicksOf(centre, EffectKind.DAZED);
        int edgeDaze = remainingTicksOf(atTheEdge, EffectKind.DAZED);
        FakeEnemyMob next = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{next});

        this.landAShell(tower);

        assertThat(centreDaze).isGreaterThan(edgeDaze);
        assertThat(next.activeEffectKinds()).doesNotContain(EffectKind.DAZED);
    }

    @Test
    void shrapnelMakesWhatAHeavysBlastReachesBleedAShareOfItsHitThereAndANormalBleedsNothing() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.HEAVY, ShellKind.NORMAL), SHRAPNEL);
        float edge = tower.parts().published().stats().value(TowerStat.BLAST_EDGE) * SCALE;
        FakeEnemyMob centre = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob nearTheEdge = this.enemyAt(tower, OUT, edge - 2).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{centre, nearTheEdge});
        this.landAShell(tower);
        FakeEnemyMob next = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{next});

        this.landAShell(tower);

        float centreShare = (float) bleedPerCellOf(centre) / centre.onlyHitAmount();
        float edgeShare = (float) bleedPerCellOf(nearTheEdge) / nearTheEdge.onlyHitAmount();
        assertThat(nearTheEdge.onlyHitAmount()).isLessThan(centre.onlyHitAmount());
        assertThat(edgeShare).isPositive().isCloseTo(centreShare, within(0.01f));
        assertThat(next.activeEffectKinds()).doesNotContain(EffectKind.BLEEDING);
    }

    @Test
    void aHeavysBleedCountsFromWhatItsBlastGotPastTheEnemysDefences() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.HEAVY), SHRAPNEL);
        FakeEnemyMob bare = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob armored = this.enemyAt(tower, OUT, 0).takingShareOfEveryHit(0.5f);
        this.context.enemies().setEnemies(new EnemyMob[]{bare, armored});

        this.landAShell(tower);

        assertThat(armored.onlyHitAmount()).isEqualTo(bare.onlyHitAmount());
        assertThat((float) bleedPerCellOf(armored)).isCloseTo(bleedPerCellOf(bare) * 0.5f, within(1f));
    }

    private static int bleedPerCellOf(FakeEnemyMob enemy) {
        return enemy.activeEffects().stream().map(Effect::dynamics)
                .flatMap(dynamics -> dynamics instanceof EffectDynamics.Distance distance ? Stream.of(distance) : Stream.empty())
                .findFirst().orElseThrow().perCell().amount();
    }

    @Test
    void aBleedLandsAsPeriodicDamagePastArmorAndPlating() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.HEAVY), SHRAPNEL);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});
        this.landAShell(tower);
        Effect bleed = target.activeEffects().stream()
                .filter(effect -> effect.kind() == EffectKind.BLEEDING).findFirst().orElseThrow();

        bleed.sink().apply(Damage.physical(100));

        AttackProfile dealtBy = target.attackers().getLast();
        assertThat(dealtBy.delivery()).isEqualTo(Delivery.PERIODIC);
        assertThat(dealtBy.penetrate(DamageType.PHYSICAL, 50f)).isZero();
        assertThat(dealtBy.penetrateFlatReduction(200f)).isZero();
    }

    @Test
    void aNapalmShellBlastsForMagicAndItsGroundSetsEnemiesAlight() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NAPALM), NAPALM);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});

        this.landAShell(tower);
        this.context.zones().doTick(1);

        assertThat(target.hits().getFirst().type()).isEqualTo(DamageType.MAGIC);
        assertThat(target.hits().getFirst().amount())
                .isEqualTo(Math.round(tower.parts().published().stats().damage()));
        assertThat(this.zoneKinds()).containsExactly(ZoneKind.BURNING_GROUND);
        assertThat(target.activeEffectKinds()).contains(EffectKind.BURN);
    }

    @Test
    void aTarShellLeavesTarWhereItLands() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.TAR), TAR_SHELL);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});

        this.landAShell(tower);

        assertThat(this.zoneKinds()).containsExactly(ZoneKind.TAR);
        assertThat(this.context.zones().zones().getFirst().x()).isEqualTo(target.getX());
    }

    /** The ground the payload shell of a Mortar owning {@code nodes} leaves, one pulse after it lands. */
    private static Zone payloadGround(UpgradeNode... nodes) {
        GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
        ComposedTower<MortarTower> tower = mortar(world, 3, 3, nodes);
        MortarTower.loadMagazine(tower, MagazineFixtures.frontedBy(ShellKind.CRYO));
        world.enemies().setEnemies(new EnemyMob[]{FakeEnemyMob.at(tower.getX() + OUT, tower.getY())});
        for (int t = 1; t < 200 && world.projectiles().getProjectiles().isEmpty(); t++) {
            tower.doTick(t);
        }
        TowerFixtures.flyProjectilesToCompletion(world);
        world.zones().doTick(1);
        return world.zones().zones().getFirst();
    }

    @Test
    void aMagazineDrawnAfreshHoldsWhatItsBuildDrawsInPlaceOfTheOpener() {
        GameWorld rolledHigh = WorldFixtures.newWorldOnBoard(() -> 0.99, SCALE, 20, 20);
        ComposedTower<MortarTower> tower = mortar(rolledHigh, 3, 3, NAPALM);

        MortarTower.drawMagazineAfresh(tower);

        assertThat(tower.kind().scene().magazine().shells()).hasSize(Magazine.capacityFor(1)).containsOnly(ShellKind.NAPALM);
    }

    @ParameterizedTest
    @CsvSource({"NAPALM, true, true", "NORMAL, true, false", "NAPALM, false, false"})
    void aNormalShellsBlastCarriesThePayloadsGroundOnlyRightBehindAPayloadWithCoatedShells(ShellKind inFront,
            boolean coated, boolean burns) {
        UpgradeNode[] nodes = coated ? new UpgradeNode[]{NAPALM, COATED_SHELLS} : new UpgradeNode[]{NAPALM};
        ComposedTower<MortarTower> tower = this.towerWith(nodes);
        MortarTower.loadMagazine(tower, MagazineFixtures.firedAfter(inFront, ShellKind.NORMAL));
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});

        this.landAShell(tower);

        assertThat(target.hasEffect(EffectKind.BURN)).isEqualTo(burns);
    }

    @Test
    void aNormalRightBehindAGroundThatHitsDirectlyLandsOnePhysicalHitAndTheShareItsSheetShowsAsMagic() {
        ComposedTower<MortarTower> tower = this.towerWith(CRYO, COATED_SHELLS);
        MortarTower.loadMagazine(tower, MagazineFixtures.firedAfter(ShellKind.CRYO, ShellKind.NORMAL));
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});
        TowerStats stats = tower.parts().published().stats();
        ShellProfile.Carry carry = tower.kind().scene().shellProfiles().stream().flatMap(profile -> profile.carry().stream())
                .findFirst().orElseThrow();

        this.landAShell(tower);

        assertThat(carry.share().strength()).isPositive();
        assertThat(target.hits()).containsExactly(
                Damage.physical(ShellKind.NORMAL.damage(stats)),
                Damage.magic(carry.share().strength()));
        assertThat(target.hasEffect(EffectKind.FREEZE)).isFalse();
        assertThat(tower.kind().scene().getBlastMarks().getFirst().look()).isEqualTo(ShellKind.CRYO.look());
    }

    @Test
    void lastingMixMakesAPayloadsGroundLastLonger() {
        Zone plain = payloadGround(CRYO);

        Zone lasting = payloadGround(CRYO, COATED_SHELLS, LASTING_MIX);

        assertThat(lasting.lifeLeft()).isGreaterThan(plain.lifeLeft());
    }

    @Test
    void aNukeHitsAsItsShareOfTwoHeaviesOverAWiderCoreAndLeavesFalloutThatSickens() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NUKE), FUSION);
        float core = tower.parts().published().stats().value(TowerStat.AREA_RADIUS) * SCALE;
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob pastANormalCore = this.enemyAt(tower, OUT, core + 4).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{target, pastANormalCore});

        this.landAShell(tower);
        this.context.zones().doTick(1);

        int twoHeavies = Math.round(ShellKind.NUKE_HEAVIES * (tower.parts().published().stats().damage() + tower.parts().published().stats().value(TowerStat.HEAVY_DAMAGE)));
        assertThat(target.hits().getFirst().amount()).isEqualTo(twoHeavies);
        assertThat(pastANormalCore.hits().getFirst().amount()).isEqualTo(twoHeavies);
        assertThat(this.zoneKinds()).containsExactly(ZoneKind.FALLOUT);
        assertThat(target.activeEffectKinds()).contains(EffectKind.SICKENED, EffectKind.DEAD_ZONE)
                .doesNotContain(EffectKind.POISON);
    }

    @Test
    void aNukesFlashIrradiatesEveryEnemyOnTheBoardHiddenOrFarFromItsBlast() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.NUKE), FUSION);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        FakeEnemyMob farAndHidden = this.enemyAt(tower, -OUT, 10 * SCALE).hidden();
        this.context.enemies().setEnemies(new EnemyMob[]{target, farAndHidden});

        this.landAShell(tower);

        assertThat(farAndHidden.hits()).isEmpty();
        assertThat(target.activeEffectKinds()).contains(EffectKind.IRRADIATED);
        assertThat(farAndHidden.activeEffectKinds()).contains(EffectKind.IRRADIATED);
    }

    @Test
    void aFlareLeavesAFlareThatRevealsAnEnemyInsideAndANewOnePutsOutTheOldest() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.FLARE, ShellKind.FLARE, ShellKind.FLARE, ShellKind.FLARE),
                FLARE);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});
        this.landAShell(tower);
        this.context.zones().doTick(1);
        boolean revealed = target.activeEffectKinds().contains(EffectKind.REVEALED);

        for (int i = 0; i < 3; i++) {
            this.landAShell(tower);
        }

        List<Zone> flares = this.context.zones().zones();
        assertThat(revealed).isTrue();
        assertThat(flares).extracting(Zone::kind).containsOnly(ZoneKind.FLARE);
        assertThat(flares.getFirst().isBurning()).isFalse();
        assertThat(flares.subList(1, flares.size())).hasSize(3).allMatch(Zone::isBurning);
    }

    @Test
    void deepCrackMakesEachShellsShareOfCrackWorthMoreStacks() {
        ComposedTower<MortarTower> tower = this.towerWith(DEEP_CRACK);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});

        this.landAShell(tower);

        assertThat(target.effectStacks(EffectKind.CRACKED)).isEqualTo(DEEP_CRACK_STACKS);
    }

    @Test
    void predictiveFireAimsWhereAWalkingEnemyWillBeWhenTheShellLands() {
        ComposedTower<MortarTower> plain = this.towerAt(3, 3);
        ComposedTower<MortarTower> predictive = mortar(this.context, 12, 3, PREDICTIVE_FIRE);
        FakeEnemyMob walker = this.enemyAt(plain, OUT, 0).walkingBy(0, 2);
        FakeEnemyMob walker2 = this.enemyAt(predictive, OUT, 0).walkingBy(0, 2);
        this.context.enemies().setEnemies(new EnemyMob[]{walker, walker2});

        this.landAShell(plain);
        this.landAShell(predictive);

        double plainLanding = plain.kind().scene().getBlastMarks().isEmpty() ? Double.NaN : plain.kind().scene().getBlastMarks().getFirst().at().y();
        double predictiveLanding = predictive.kind().scene().getBlastMarks().getFirst().at().y();
        assertThat(plainLanding).isEqualTo(walker.getY());
        assertThat(predictiveLanding).isGreaterThan(walker2.getY());
    }

    @Test
    void predictiveFireShellsThePackOverTheLoneEnemyFurthestAlong() {
        ComposedTower<MortarTower> tower = this.towerWith(PREDICTIVE_FIRE);
        FakeEnemyMob lone = this.enemyAt(tower, 0, -OUT).withProgression(900).atPathShare(0.6f);
        FakeEnemyMob packed = this.enemyAt(tower, OUT, 0).withProgression(10).atPathShare(0.5f);
        FakeEnemyMob near = this.enemyAt(tower, OUT, SCALE / 2.0).withProgression(5).atPathShare(0.5f);
        this.context.enemies().setEnemies(new EnemyMob[]{lone, packed, near});

        this.landAShell(tower);

        assertThat(packed.hits()).isNotEmpty();
        assertThat(lone.hits()).isEmpty();
    }

    @Test
    void aShellsProfileIsTheHitItWouldLandWithAndWhatItsPickAdds() {
        ComposedTower<MortarTower> tower = this.towerWith(CONCUSSION, DEEP_CRACK);
        TowerStats stats = tower.parts().published().stats();

        Map<ShellKind, ShellProfile> profiles = tower.kind().scene().shellProfiles().stream()
                .collect(Collectors.toMap(ShellProfile::kind, profile -> profile));

        ShellProfile heavy = profiles.get(ShellKind.HEAVY);
        ShellProfile normal = profiles.get(ShellKind.NORMAL);
        assertThat(heavy.hit().amount()).isEqualTo(Math.round(stats.damage() + stats.value(TowerStat.HEAVY_DAMAGE)));
        assertThat(heavy.blast().applies()).containsExactly(EffectKind.DAZED, EffectKind.CRACKED);
        assertThat(normal.blast().applies()).containsExactly(EffectKind.CRACKED);
        assertThat(heavy.cellsPerSecond()).isLessThan(normal.cellsPerSecond());
    }

    @Test
    void aPayloadsProfileShowsTheGroundItLeavesAndWhatItsFirstPulseDealsThere() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.CRYO), CRYO, COATED_SHELLS, LASTING_MIX);
        FakeEnemyMob target = this.enemyAt(tower, OUT, 0);
        this.context.enemies().setEnemies(new EnemyMob[]{target});
        ShellProfile.Ground shown = tower.kind().scene().shellProfiles().stream().filter(profile -> profile.kind() == ShellKind.CRYO)
                .flatMap(profile -> profile.ground().stream()).findFirst().orElseThrow();

        this.landAShell(tower);
        this.context.zones().doTick(1);

        assertThat(this.context.zones().zones().getFirst().radius()).isCloseTo(shown.radiusCells() * SCALE, within(0.01f));
        assertThat(target.hits()).last().isEqualTo(Damage.magic(shown.pulse().strength()));
        assertThat(remainingTicksOf(target, EffectKind.CHILL)).isEqualTo(shown.pulse().slow().holdTicks());
    }

    @Test
    void moreDamageMakesEveryKindOfShellHitHarderByTheSamePointsAndANukeByItsShareOfTwoHeavies() {
        ComposedTower<MortarTower> plain = this.towerWith(NAPALM, FUSION);
        ComposedTower<MortarTower> buffed = TowerFixtures.buffed(this.towerWith(NAPALM, FUSION), this.context,
                TowerModifiers.damage(10f));

        Map<ShellKind, Integer> plainHits = hitsByKind(plain);
        Map<ShellKind, Integer> buffedHits = hitsByKind(buffed);

        int more = DamageUnits.ofPoints(10f);
        assertThat(plainHits).containsKeys(ShellKind.NORMAL, ShellKind.HEAVY, ShellKind.NAPALM, ShellKind.NUKE);
        plainHits.forEach((kind, hit) -> assertThat(buffedHits.get(kind))
                .as(kind.name()).isEqualTo(hit + (kind == ShellKind.NUKE ? Math.round(ShellKind.NUKE_HEAVIES * more) : more)));
    }

    private static Map<ShellKind, Integer> hitsByKind(ComposedTower<MortarTower> tower) {
        return tower.kind().scene().shellProfiles().stream()
                .collect(Collectors.toMap(ShellProfile::kind, profile -> profile.hit().amount()));
    }

    @Test
    void predictiveFireLeadsAFasterShellLess() {
        double slowLead = predictiveLead(StatModifiers.none());

        double fastLead = predictiveLead(TowerModifiers.projectileSpeed(1f));

        assertThat(fastLead).isPositive().isLessThan(slowLead);
    }

    /** How far ahead of a walking enemy a Predictive Fire Mortar given {@code buff} lands a Normal shell. */
    private static double predictiveLead(StatModifiers<TowerStat> buff) {
        GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
        ComposedTower<MortarTower> tower = mortar(world, 3, 3, PREDICTIVE_FIRE);
        TowerFixtures.buffed(tower, world, buff);
        MortarTower.loadMagazine(tower, MagazineFixtures.frontedBy(ShellKind.NORMAL));
        FakeEnemyMob walker = FakeEnemyMob.at(tower.getX() + OUT, tower.getY()).walkingBy(0, 2);
        world.enemies().setEnemies(new EnemyMob[]{walker});
        for (int t = 1; t < 200 && world.projectiles().getProjectiles().isEmpty(); t++) {
            tower.doTick(t);
        }
        TowerFixtures.flyProjectilesToCompletion(world);
        return tower.kind().scene().getBlastMarks().getFirst().at().y() - walker.getY();
    }

    /** The looks of the shells a Mortar fired, in the order fired, and the ticks it fired them on. */
    private record Firing(List<ShellLook> looks, List<Integer> ticks) {
    }

    private Firing fireFor(ComposedTower<MortarTower> tower, int ticks) {
        List<ShellLook> looks = new ArrayList<>();
        List<Integer> fired = new ArrayList<>();
        for (int t = 1; t <= ticks; t++) {
            int before = this.context.projectiles().getProjectiles().size();
            tower.doTick(t);
            List<Projectile> flying = this.context.projectiles().getProjectiles();
            if (flying.size() > before) {
                looks.add(((CannonballProjectile) flying.getLast()).look());
                fired.add(t);
            }
        }
        return new Firing(looks, fired);
    }

    @Test
    void aBarrageFiresTheThreeFrontShellsOneAfterAnotherAndReloadsLonger() {
        ComposedTower<MortarTower> plain = this.loaded(List.of(ShellKind.NORMAL));
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(plain, OUT, 0)});
        Firing single = this.fireFor(plain, 400);
        this.context.projectiles().clear();
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.HEAVY, ShellKind.NORMAL, ShellKind.HEAVY), BARRAGE);
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, OUT, 0)});

        Firing barrage = this.fireFor(tower, 400);

        assertThat(barrage.looks().subList(0, 3)).containsExactly(ShellLook.HEAVY, ShellLook.NORMAL, ShellLook.HEAVY);
        assertThat(barrage.ticks().get(1)).isGreaterThan(barrage.ticks().get(0));
        assertThat(barrage.ticks().get(3) - barrage.ticks().get(0))
                .isGreaterThan(single.ticks().get(1) - single.ticks().get(0));
    }

    @Test
    void carpetBombingSneaksANormalBetweenEachTwoShellsItLoads() {
        ComposedTower<MortarTower> tower = this.loaded(List.of(ShellKind.HEAVY, ShellKind.HEAVY, ShellKind.HEAVY), CARPET_BOMBING);
        this.context.setPath(new Path(List.of(new Vec2(0, tower.getY()), new Vec2(2000, tower.getY()))));
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, OUT + SCALE, 0)});

        Firing carpet = this.fireFor(tower, 400);

        assertThat(carpet.looks().subList(0, 5)).containsExactly(ShellLook.HEAVY, ShellLook.NORMAL, ShellLook.HEAVY,
                ShellLook.NORMAL, ShellLook.HEAVY);
    }

    @Test
    void carpetBombingLaysItsShellsAlongThePathCentredOnTheTarget() {
        ComposedTower<MortarTower> tower = this.towerWith(CARPET_BOMBING);
        FakeEnemyMob target = this.enemyAt(tower, OUT + SCALE, 0);
        this.context.setPath(new Path(List.of(new Vec2(0, tower.getY()), new Vec2(2000, tower.getY()))));
        this.context.enemies().setEnemies(new EnemyMob[]{target});
        Set<BlastMark> landed = new LinkedHashSet<>();

        for (int t = 1; t <= 200 && landed.size() < 5; t++) {
            tower.doTick(t);
            this.context.projectiles().doTick(t);
            landed.addAll(tower.kind().scene().getBlastMarks());
        }

        List<Double> landedAt = landed.stream().map(mark -> mark.at().x()).toList();
        assertThat(landed).hasSize(5).allMatch(mark -> mark.at().y() == tower.getY());
        assertThat(landedAt.get(2)).isCloseTo(target.getX(), within(1.0));
        assertThat(landedAt).isSortedAccordingTo((a, b) -> Double.compare(b, a));
    }

    @Test
    void theReloadAfterAFiringLastsTheLoadTimeOfTheShellLoadedNext() {
        ComposedTower<MortarTower> tower = TowerFixtures.buffed(this.loaded(List.of(ShellKind.NORMAL, ShellKind.NORMAL, ShellKind.HEAVY)),
                this.context, TowerModifiers.normalLoad(-0.5f));
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, OUT, 0)});

        List<Integer> firedAt = this.ticksOfFirings(tower, 3);

        int beforeTheNormal = firedAt.get(1) - firedAt.get(0);
        int beforeTheHeavy = firedAt.get(2) - firedAt.get(1);
        assertThat(beforeTheHeavy).isEqualTo(2 * beforeTheNormal);
    }

    @Test
    void chainLoadShortensOnlyALightShellLoadedRightAfterALightOne() {
        ComposedTower<MortarTower> tower = TowerFixtures.buffed(this.loaded(List.of(ShellKind.HEAVY, ShellKind.NORMAL, ShellKind.FLARE),
                FLARE), this.context, TowerFixtures.flat(TowerStat.CHAIN_LOAD, -0.5f));
        this.context.enemies().setEnemies(new EnemyMob[]{this.enemyAt(tower, OUT, 0)});

        List<Integer> firedAt = this.ticksOfFirings(tower, 3);

        int afterTheHeavy = firedAt.get(1) - firedAt.get(0);
        int afterTheNormal = firedAt.get(2) - firedAt.get(1);
        assertThat(afterTheHeavy).isEqualTo(2 * afterTheNormal);
    }

    @Test
    void theFireRateRowWeighsEachKindsLoadTimeByItsChance() {
        ComposedTower<MortarTower> plain = this.towerAt(3, 3);
        float plainRate = fireRateOf(plain);
        ComposedTower<MortarTower> quick = TowerFixtures.buffed(this.towerAt(6, 6), this.context, TowerModifiers.normalLoad(-0.5f));
        float loadTime = (float) quick.kind().scene().shellChances().entrySet().stream()
                .mapToDouble(entry -> entry.getValue() * (entry.getKey().loadStat() == TowerStat.NORMAL_LOAD ? 0.5 : 1.0))
                .sum();

        float quickRate = fireRateOf(quick);

        assertThat(quickRate).isCloseTo(plainRate / loadTime, within(1e-3f));
    }

    private static float fireRateOf(ComposedTower<MortarTower> tower) {
        return tower.inspect().stats().stream().filter(line -> line.stat() == TowerStatRow.FIRE_RATE)
                .findFirst().orElseThrow().current();
    }

    @Test
    void aVolleyShowsItsShellsASecondOverTheWholeCycle() {
        ComposedTower<MortarTower> single = this.towerWith();
        ComposedTower<MortarTower> volley = mortar(this.context, 6, 6, BARRAGE);

        TowerStatLine before = single.inspect().stats().stream().filter(line -> line.stat() == TowerStatRow.FIRE_RATE)
                .findFirst().orElseThrow();
        TowerStatLine after = volley.inspect().stats().stream().filter(line -> line.stat() == TowerStatRow.FIRE_RATE)
                .findFirst().orElseThrow();

        assertThat(after.current()).isGreaterThan(before.current());
    }

    @Test
    void theShellLoadingShowsAsAConditionUnlessItIsANormal() {
        ComposedTower<MortarTower> heavy = this.loaded(List.of(ShellKind.HEAVY));
        ComposedTower<MortarTower> normal = this.loaded(List.of(ShellKind.NORMAL));

        List<TowerBuffState> loadingHeavy = heavy.liveReadout().conditions();

        assertThat(loadingHeavy).extracting(TowerBuffState::term).contains(TowerTerm.HEAVY_SHELL);
        assertThat(normal.liveReadout().conditions()).extracting(TowerBuffState::term).doesNotContain(TowerTerm.HEAVY_SHELL);
    }
}
