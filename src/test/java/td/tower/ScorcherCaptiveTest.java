package td.tower;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.TowerFreeze;
import td.tower.ability.AbilityBar;
import td.tower.scorcher.Aftermath;
import td.tower.scorcher.AftermathMechanic;
import td.tower.scorcher.BurningLine;
import td.tower.scorcher.CaptiveFollowUp;
import td.tower.scorcher.CoreMechanic;
import td.tower.scorcher.FollowUpMechanic;
import td.tower.scorcher.FuelMechanic;
import td.tower.scorcher.PreyHold;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherMechanic;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.SingeMechanic;
import td.tower.scorcher.UnchainedMechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZonePulse;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.withinPercentage;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** What a Scorcher's fire leaves once it is over, and the captive Unchained breaks loose. */
class ScorcherCaptiveTest {

    private static final UpgradeNode DAEMON = UpgradeNode.of("test.daemon", "Daemon", 1);
    private static final UpgradeNode DRAGON = UpgradeNode.of("test.dragon", "Dragon", 1);
    private static final UpgradeNode YETI = UpgradeNode.of("test.yeti", "Yeti", 1);
    private static final UpgradeNode SNAP = UpgradeNode.of("test.snap", "Snap", 1);
    private static final UpgradeNode PASS_ON = UpgradeNode.of("test.pass_on", "Pass on", 1);
    private static final UpgradeNode BURN_ON = UpgradeNode.of("test.burn_on", "Burn on", 1);
    private static final float SHATTER_POINTS = 8f;
    private static final UpgradeNode BURST = UpgradeNode.of("test.burst", "Burst", 1)
            .withModifiers(TowerModifiers.shatterDamage(SHATTER_POINTS));
    private static final UpgradeNode LOOSE = UpgradeNode.of("test.loose", "Loose", 1);
    private static final UpgradeNode BAND = UpgradeNode.of("test.band", "Band", 1);
    private static final float PASS_REACH_CELLS = 2f;
    private static final float PASS_REACH = PASS_REACH_CELLS * BoardFixtures.SCALE;
    /** Ground that outlasts every breath of a test. */
    private static final BurningLine LASTING_LINE = new BurningLine(DamageUnits.ofPoints(1f), 100_000, 0.5f, 1f);
    private static final float SHATTER_REACH_CELLS = 1f;
    private static final float FUEL_PER_UNIT = 100f;
    private static final int SECOND = Math.round(TickRate.TICKS_PER_SECOND);
    /** Every pulse it counts freezes, for a second. */
    private static final ZonePulse.Freeze EVERY_PULSE = new ZonePulse.Freeze(1, SECOND);
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open().withMechanics(),
            UpgradeTier.gated(60).withMechanics(),
            UpgradeTier.gated(120), UpgradeTier.gated(200), UpgradeTier.gated(500));
    private static final MechanicCatalogue<ScorcherMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), () -> new FuelMechanic(ScorcherFuel.OIL, PreyHold.none())),
            entry(UpgradeTree.tierNodeId(1), () -> new SingeMechanic(1)),
            entry(DAEMON.id(), () -> new FuelMechanic(ScorcherFuel.DAEMONS_BLOOD, PreyHold.none())),
            entry(DRAGON.id(), () -> new FuelMechanic(ScorcherFuel.DRAGONS_BREATH, PreyHold.none())),
            entry(YETI.id(), () -> new FuelMechanic(ScorcherFuel.YETIS_BREATH, PreyHold.none())),
            entry(SNAP.id(), () -> new FollowUpMechanic(new CaptiveFollowUp(0f, 0f, 0f, EVERY_PULSE),
                    EffectKind.CHILL)),
            entry(PASS_ON.id(), () -> new AftermathMechanic(new Aftermath(PASS_REACH_CELLS, BurningLine.none(), 0f),
                    EffectKind.SOULFIRE)),
            entry(BURN_ON.id(), () -> new AftermathMechanic(new Aftermath(0f, LASTING_LINE, 0f), EffectKind.BURN)),
            entry(BURST.id(), () -> new AftermathMechanic(new Aftermath(0f, BurningLine.none(), SHATTER_REACH_CELLS),
                    EffectKind.CHILL)),
            entry(LOOSE.id(), () -> new UnchainedMechanic(FUEL_PER_UNIT)),
            entry(BAND.id(), CoreMechanic::new));
    private static final int THAWS = 400;
    /** More than any fire of a test takes to do what the test waits for. */
    private static final int AT_MOST = 60 * SECOND;

    private final GameWorld board = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);

    private static ComposedTower<ScorcherTower> tower(GameWorld world, int x, int y, UpgradeNode... nodes) {
        return TowerFixtures.scorcherOwning(world, x, y, UpgradeTree.of(TIERS, List.of(nodes), List.of()), MECHANICS);
    }

    /** A tower whose centre is at (112, 112), its nozzle facing +X, on the open board. */
    private ComposedTower<ScorcherTower> tower(UpgradeNode... nodes) {
        return tower(this.board, 3, 3, nodes);
    }

    private static void tickThrough(ComposedTower<ScorcherTower> tower, int fromInclusive, int toInclusive) {
        for (int t = fromInclusive; t <= toInclusive; t++) {
            tower.beginTick(t);
            tower.doTick(t);
        }
    }

    /** Ticks {@code tower} from {@code from} until {@code done} holds; the last tick it took. */
    private static int tickUntil(ComposedTower<ScorcherTower> tower, int from, BooleanSupplier done) {
        int t = from;
        while (!done.getAsBoolean()) {
            assertThat(t - from).as("ticks waited").isLessThan(AT_MOST);
            tower.beginTick(t);
            tower.doTick(t);
            t++;
        }
        return t;
    }

    private static float held(EnemyMob enemy, EffectKind pool) {
        return (float) enemy.activeEffects().stream().filter(effect -> effect.kind() == pool)
                .mapToDouble(Effect::fuelLevel).sum();
    }

    private static float fuelApplied(List<Effect> applied, EffectKind pool) {
        return (float) applied.stream().filter(effect -> effect.kind() == pool).mapToDouble(Effect::fuelLevel).sum();
    }

    private static List<Effect> appliedSince(FakeEnemyMob enemy, int before) {
        return enemy.appliedEffects().subList(before, enemy.appliedEffects().size());
    }

    private static boolean stopped(FakeEnemyMob enemy) {
        return enemy.appliedEffects().stream()
                .anyMatch(effect -> effect.kind() == EffectKind.DAZED || effect.kind() == EffectKind.FREEZE);
    }

    private static float strain(ComposedTower<ScorcherTower> tower) {
        return tower.abilities().getFirst().bar().fill().inUnits();
    }

    private List<Zone> burningGround() {
        return this.board.zones().zones().stream().filter(zone -> zone.kind() == ZoneKind.BURNING_GROUND)
                .filter(Zone::isBurning).toList();
    }

    @Test
    void aDeadCarriersPoolPassesWholeAndOnceToTheNearestEnemyWithinReachEachTowerItsOwnShare() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        FakeEnemyMob nearest = FakeEnemyMob.at(-PASS_REACH / 2, 0);
        FakeEnemyMob further = FakeEnemyMob.at(-PASS_REACH * 3 / 4, 0);
        EnemyFixtures.spawn(world, carrier, nearest, further);
        ComposedTower<ScorcherTower> first = tower(world, 0, 1, DAEMON, PASS_ON);
        ComposedTower<ScorcherTower> second = tower(world, 1, 0, DAEMON, PASS_ON);
        for (int t = 1; t <= 10; t++) {
            first.doTick(t);
            second.doTick(t);
        }
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        float held = held(carrier, EffectKind.SOULFIRE);
        int nearestBefore = nearest.appliedEffects().size();
        int furtherBefore = further.appliedEffects().size();

        EnemyFixtures.tickEnemies(world, 11, 20);

        List<Effect> passed = appliedSince(nearest, nearestBefore);
        assertThat(held).isPositive();
        assertThat(passed).hasSize(2);
        assertThat(fuelApplied(passed, EffectKind.SOULFIRE)).isCloseTo(held, within(1f));
        assertThat(further.appliedEffects()).hasSize(furtherBefore);
    }

    @Test
    void aDeadCarriersPoolPassesToNoEnemyBeyondItsReach() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        FakeEnemyMob beyond = FakeEnemyMob.at(-PASS_REACH * 3 / 2, 0);
        EnemyFixtures.spawn(world, carrier, beyond);
        ComposedTower<ScorcherTower> tower = tower(world, 0, 1, DAEMON, PASS_ON);
        tickThrough(tower, 1, 10);
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());

        EnemyFixtures.tickEnemies(world, 11, 20);

        assertThat(held(carrier, EffectKind.SOULFIRE)).isPositive();
        assertThat(beyond.appliedEffects()).isEmpty();
    }

    @Test
    void anHeirWhoseTenacityIsLoweredTakesExactlyWhatTheDeadCarrierHeld() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        EnemyMob heir = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("frail")
                .withHealthAndPrice(1_000_000, 1).withTenacity(-50f));
        ComposedTower<ScorcherTower> tower = tower(world, 0, 1, DAEMON, PASS_ON);
        tickThrough(tower, 1, 10);
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        float held = held(carrier, EffectKind.SOULFIRE);
        float heirBefore = held(heir, EffectKind.SOULFIRE);

        carrier.doTick(11);

        assertThat(held).isPositive();
        assertThat(held(heir, EffectKind.SOULFIRE) - heirBefore).isCloseTo(held, within(1f));
    }

    @Test
    void aDeadCarriersPoolSkipsTheNearestEnemyThatCannotCarryItForTheNextWithinReach() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        FakeEnemyMob immune = FakeEnemyMob.at(-PASS_REACH / 4, 0).immuneTo(EffectKind.SOULFIRE);
        FakeEnemyMob next = FakeEnemyMob.at(-PASS_REACH / 2, 0);
        EnemyFixtures.spawn(world, carrier, immune, next);
        ComposedTower<ScorcherTower> tower = tower(world, 0, 1, DAEMON, PASS_ON);
        tickThrough(tower, 1, 10);
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        float held = held(carrier, EffectKind.SOULFIRE);
        int nextBefore = next.appliedEffects().size();

        EnemyFixtures.tickEnemies(world, 11, 20);

        assertThat(held).isPositive();
        assertThat(immune.appliedEffects()).isEmpty();
        assertThat(fuelApplied(appliedSince(next, nextBefore), EffectKind.SOULFIRE)).isCloseTo(held, within(1f));
    }

    @Test
    void aBreathOverItsOwnStillBurningGroundLaysNoneAndOneOverGroundGoneOutLaysItAgain() {
        ComposedTower<ScorcherTower> tower = this.tower(DRAGON, BURN_ON);
        EnemyFixtures.spawn(this.board, FakeEnemyMob.at(150, 112));
        int t = tickUntil(tower, 1, () -> !this.burningGround().isEmpty());
        int firstLine = this.burningGround().size();

        t = tickUntil(tower, t, tower.kind()::isStreaming);
        t = tickUntil(tower, t, () -> !tower.kind().isStreaming());
        int afterSecond = this.burningGround().size();
        this.burningGround().forEach(Zone::putOut);
        t = tickUntil(tower, t, tower.kind()::isStreaming);
        tickUntil(tower, t, () -> !tower.kind().isStreaming());

        assertThat(firstLine).isPositive();
        assertThat(afterSecond).isEqualTo(firstLine);
        assertThat(this.burningGround()).hasSize(firstLine);
    }

    @Test
    void shatterBurstsOnlyTheIceItsOwnStreamMade() {
        ComposedTower<ScorcherTower> tower = this.tower(YETI, SNAP, BURST);
        FakeEnemyMob frozenByIt = FakeEnemyMob.at(125, 112);
        FakeEnemyMob besideIt = FakeEnemyMob.at(125, 135);
        FakeEnemyMob frozenElsewhere = FakeEnemyMob.at(172, 112);
        FakeEnemyMob besideThat = FakeEnemyMob.at(190, 112);
        frozenElsewhere.applyEffect(Effect.freeze(SECOND, DamageSink.none()));
        frozenElsewhere.immuneTo(EffectKind.FREEZE);
        List<FakeEnemyMob> everyone = List.of(frozenByIt, besideIt, frozenElsewhere, besideThat);
        EnemyFixtures.spawn(this.board, frozenByIt, besideIt, frozenElsewhere, besideThat);

        for (int t = 1; t <= AT_MOST && (besideIt.hits().isEmpty() || t <= 3 * SECOND); t++) {
            tower.doTick(t);
            everyone.forEach(FakeEnemyMob::tickEffects);
        }

        assertThat(besideIt.hits()).extracting(hit -> DamageUnits.inPoints(hit.amount())).contains(SHATTER_POINTS);
        assertThat(besideThat.hits()).isEmpty();
    }

    @Test
    void itsStreamEarnsStrainByTheFuelItBurnsFromItsTank() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        EnemyFixtures.spawn(this.board, FakeEnemyMob.at(150, 112));
        tower.doTick(1);
        float atFirst = strain(tower);
        float tankAtFirst = tower.kind().tank().share();

        tickThrough(tower, 2, 10);

        float burned = (tankAtFirst - tower.kind().tank().share()) * tower.parts().published().stats().value(TowerStat.TANK);
        assertThat(burned).isPositive();
        assertThat(strain(tower) - atFirst).isCloseTo(burned / FUEL_PER_UNIT, within(0.01f));
    }

    static Stream<Arguments> captives() {
        return Stream.of(Arguments.of(DAEMON), Arguments.of(DRAGON), Arguments.of(YETI));
    }

    @ParameterizedTest
    @MethodSource("captives")
    void itsCaptiveBreaksLooseOnlyOnceChargedAndPaysTheCostItsBarShowsStoppingAnEnemyOutOfReach(UpgradeNode captive) {
        ComposedTower<ScorcherTower> tower = this.tower(captive, LOOSE);
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(this.board, away);
        tickThrough(tower, 1, 5);
        boolean stoppedUncharged = stopped(away);
        int cost = tower.abilities().getFirst().ability().cost();

        tower.fillAbilityBars();
        tickThrough(tower, 6, 6);
        tickUntil(tower, 7, () -> tower.kind().looseCaptives().isEmpty());

        assertThat(stoppedUncharged).isFalse();
        assertThat(stopped(away)).isTrue();
        assertThat(strain(tower)).isEqualTo(AbilityBar.CAPACITY - cost);
    }

    @Test
    void aLooseCaptiveHoversOverTheCrowdItsTowerMayAimAtAndNeverOverAHiddenOne() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        EnemyFixtures.spawn(this.board, FakeEnemyMob.at(400, 112), FakeEnemyMob.at(410, 112),
                FakeEnemyMob.at(400, 400), FakeEnemyMob.ghostAt(405, 400), FakeEnemyMob.ghostAt(395, 400),
                FakeEnemyMob.ghostAt(400, 405));
        tickThrough(tower, 1, 1);

        tower.fillAbilityBars();
        tickThrough(tower, 2, 2);

        assertThat(tower.kind().looseCaptives()).singleElement()
                .satisfies(loose -> assertThat(loose.at().y()).isEqualTo(112d));
    }

    @Test
    void aLooseCaptiveGoesBackToItsChainsOnceItsTowerHoldsAnotherCaptive() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(this.board, away);
        tickThrough(tower, 1, 1);
        tower.fillAbilityBars();
        tickThrough(tower, 2, 3);
        boolean looseBefore = !tower.kind().looseCaptives().isEmpty();
        int pouredBefore = away.appliedEffects().size();

        tower.downgrade(DAEMON);
        tickThrough(tower, 4, 10);

        assertThat(looseBefore).isTrue();
        assertThat(tower.kind().looseCaptives()).isEmpty();
        assertThat(away.appliedEffects()).hasSize(pouredBefore);
    }

    @Test
    void aLooseCaptivePoursWithTheNodesTheTowerOwnsAndNoOther() {
        ComposedTower<ScorcherTower> bare = this.tower(DAEMON, LOOSE);
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(this.board, away);
        tickThrough(bare, 1, 1);
        bare.fillAbilityBars();
        tickThrough(bare, 2, 10);
        boolean singedByBare = away.hasEffect(EffectKind.SINGED);

        GameWorld other = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);
        ComposedTower<ScorcherTower> singeing = tower(other, 3, 3, DAEMON, LOOSE);
        singeing.earnXp(60);
        FakeEnemyMob awayToo = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(other, awayToo);
        tickThrough(singeing, 1, 1);
        singeing.fillAbilityBars();
        tickThrough(singeing, 2, 10);

        assertThat(held(away, EffectKind.SOULFIRE)).isPositive();
        assertThat(singedByBare).isFalse();
        assertThat(awayToo.hasEffect(EffectKind.SINGED)).isTrue();
    }

    @Test
    void aLooseCaptiveGoesOnWhileItsTowerIsFrozenAndChargesNothing() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(this.board, away);
        tickThrough(tower, 1, 1);
        tower.fillAbilityBars();
        tickThrough(tower, 2, 2);
        this.board.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, 3, THAWS));
        int pouredBefore = away.appliedEffects().size();
        float strainBefore = strain(tower);

        tickThrough(tower, 3, 20);

        assertThat(away.appliedEffects().size()).isGreaterThan(pouredBefore);
        assertThat(strain(tower)).isEqualTo(strainBefore);
    }

    @Test
    void aPoolPassedOnPassesWholeAgainWhenItsHeirDies() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        EnemyMob heir = EnemyFixtures.plainMob(world, 1_000_000, 1);
        FakeEnemyMob next = FakeEnemyMob.at(-PASS_REACH / 2, 0);
        EnemyFixtures.spawn(world, carrier, heir, next);
        ComposedTower<ScorcherTower> tower = tower(world, 0, 1, DAEMON, PASS_ON);
        tickThrough(tower, 1, 10);
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        float heirBefore = held(heir, EffectKind.SOULFIRE);
        carrier.doTick(11);
        float heldByHeir = held(heir, EffectKind.SOULFIRE);
        heir.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        int nextBefore = next.appliedEffects().size();

        heir.doTick(12);

        assertThat(heldByHeir).isGreaterThan(heirBefore);
        assertThat(fuelApplied(appliedSince(next, nextBefore), EffectKind.SOULFIRE)).isCloseTo(heldByHeir, within(1f));
    }

    /** What a loose captive of {@code tower} pours into an enemy far out of its reach, the cast over. */
    private static List<Effect> pouredByItsCaptive(GameWorld world, ComposedTower<ScorcherTower> tower) {
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(world, away);
        tickThrough(tower, 1, 1);
        tower.fillAbilityBars();
        tickThrough(tower, 2, 2);
        tickUntil(tower, 3, () -> tower.kind().looseCaptives().isEmpty());
        return away.appliedEffects();
    }

    @Test
    void aHoveringCaptivePoursItsTowersFlameWithNoneOfItsStreamsBands() {
        float plain = fuelApplied(pouredByItsCaptive(this.board, this.tower(DAEMON, LOOSE)), EffectKind.SOULFIRE);
        GameWorld other = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);
        ComposedTower<ScorcherTower> hotterAndBanded = TowerFixtures.buffed(tower(other, 3, 3, DAEMON, LOOSE, BAND),
                other, TowerModifiers.damageTimes(2f));

        float hotter = fuelApplied(pouredByItsCaptive(other, hotterAndBanded), EffectKind.SOULFIRE);

        assertThat(plain).isPositive();
        assertThat(hotter).isCloseTo(2 * plain, withinPercentage(2));
    }

    @Test
    void aFlyingCaptivePoursItsTowersFlameIntoAnEnemyOnceHoweverLongItPassesIt() {
        List<Effect> plain = pouredByItsCaptive(this.board, this.tower(DRAGON, LOOSE)).stream()
                .filter(effect -> effect.kind() == EffectKind.BURN).toList();
        GameWorld other = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);
        ComposedTower<ScorcherTower> hotter = TowerFixtures.buffed(tower(other, 3, 3, DRAGON, LOOSE), other,
                TowerModifiers.damageTimes(2f));

        float hotterPour = fuelApplied(pouredByItsCaptive(other, hotter), EffectKind.BURN);

        assertThat(plain).singleElement().satisfies(pour -> assertThat(pour.fuelLevel()).isPositive());
        assertThat(hotterPour).isCloseTo(2 * plain.getFirst().fuelLevel(), withinPercentage(1));
    }

    @Test
    void aFlyingCaptiveLaysItsTowersBurningLineAlongItsFlightFarPastItsReach() {
        ComposedTower<ScorcherTower> tower = this.tower(DRAGON, BURN_ON, LOOSE);
        float reach = tower.parts().published().stats().rangeReal();

        pouredByItsCaptive(this.board, tower);

        assertThat(this.burningGround()).isNotEmpty().allSatisfy(zone -> assertThat(zone.y()).isEqualTo(112d));
        assertThat(this.burningGround()).anySatisfy(zone -> assertThat(zone.x()).isGreaterThan(112 + 2 * reach));
    }

    @Test
    void switchingItsCaptiveThrowsAwayTheStrainEarned() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, DRAGON, LOOSE);
        tickThrough(tower, 1, 1);
        float atWaveStart = strain(tower);
        tower.fillAbilityBars();
        tickThrough(tower, 2, 2);
        float full = strain(tower);

        tower.downgrade(DRAGON);
        tickThrough(tower, 3, 3);

        assertThat(full).isGreaterThan(atWaveStart);
        assertThat(strain(tower)).isEqualTo(atWaveStart);
    }
}
