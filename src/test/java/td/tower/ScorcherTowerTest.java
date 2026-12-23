package td.tower;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.scorcher.CaptiveFollowUp;
import td.tower.scorcher.CoreMechanic;
import td.tower.scorcher.FollowUpMechanic;
import td.tower.scorcher.FuelMechanic;
import td.tower.scorcher.PreyHold;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherMechanic;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.SingeMechanic;
import td.tower.scorcher.TankLevel;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;
import td.zone.ZoneEffects;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;
import td.zone.ZonePulse;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Scorcher only feeds pools, so what it does shows as the effects it puts on enemies. */
class ScorcherTowerTest {

    private static final UpgradeNode CORE = UpgradeNode.of("test.core", "Core", 1);
    /** A fuel's node, whose numbers the test sets: more flow and more refill. */
    private static final float NODE_FLOW = 20f;
    private static final float NODE_REFILL = 40f;
    private static final UpgradeNode FUEL = UpgradeNode.of("test.fuel", "Fuel", 1)
            .withModifiers(TowerModifiers.flow(NODE_FLOW).plus(TowerModifiers.refill(NODE_REFILL)));
    private static final UpgradeNode DAEMON = UpgradeNode.of("test.daemon", "Daemon", 1);
    private static final UpgradeNode DRAGON = UpgradeNode.of("test.dragon", "Dragon", 1);
    private static final UpgradeNode YETI = UpgradeNode.of("test.yeti", "Yeti", 1);
    private static final UpgradeNode HOT_POOL = UpgradeNode.of("test.hot_pool", "Hot pool", 1);
    private static final UpgradeNode MELT = UpgradeNode.of("test.melt", "Melt", 1);
    private static final UpgradeNode SNAP = UpgradeNode.of("test.snap", "Snap", 1);
    private static final float HOT_POOL_POINTS = 50f;
    private static final PreyHold STRETCH = new PreyHold(3f, 0.5f, 20);
    /** A Singe whose share is worth more stacks than the first tier's. */
    private static final int DEEP_STACKS = 3;
    private static final UpgradeNode DEEP_SINGE = UpgradeNode.of("test.deep_singe", "Deep Singe", 1);
    /** The test's Cold Snap: every third counted pulse freezes for a second. */
    private static final ZonePulse.Freeze EVERY_THIRD = new ZonePulse.Freeze(3, Math.round(TickRate.TICKS_PER_SECOND));
    /** Tier 0 and Tier I each bring a mechanic of their own, as a Scorcher's do; no tier gives a bonus. */
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open().withMechanics(),
            UpgradeTier.gated(60).withMechanics(),
            UpgradeTier.gated(120), UpgradeTier.gated(200), UpgradeTier.gated(500));
    private static final MechanicCatalogue<ScorcherMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), () -> new FuelMechanic(ScorcherFuel.OIL, PreyHold.none())),
            entry(UpgradeTree.tierNodeId(1), () -> new SingeMechanic(1)),
            entry(DEEP_SINGE.id(), () -> new SingeMechanic(DEEP_STACKS)),
            entry(CORE.id(), CoreMechanic::new),
            entry(DAEMON.id(), () -> new FuelMechanic(ScorcherFuel.DAEMONS_BLOOD, PreyHold.none())),
            entry(DRAGON.id(), () -> new FuelMechanic(ScorcherFuel.DRAGONS_BREATH, STRETCH)),
            entry(YETI.id(), () -> new FuelMechanic(ScorcherFuel.YETIS_BREATH, PreyHold.none())),
            entry(HOT_POOL.id(), () -> new FollowUpMechanic(new CaptiveFollowUp(HOT_POOL_POINTS, 0f, 0f, ZonePulse.Freeze.none()),
                    EffectKind.BURN)),
            entry(MELT.id(), () -> new FollowUpMechanic(new CaptiveFollowUp(0f, 0.01f, 5f, ZonePulse.Freeze.none()),
                    EffectKind.BURN)),
            entry(SNAP.id(), () -> new FollowUpMechanic(new CaptiveFollowUp(0f, 0f, 0f, EVERY_THIRD),
                    EffectKind.CHILL)));

    private final GameWorld context = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);

    /** A tower whose centre is at (112, 112), its nozzle facing +X. */
    private ComposedTower<ScorcherTower> tower(UpgradeNode... nodes) {
        return TowerFixtures.scorcherOwning(this.context, 3, 3, UpgradeTree.of(TIERS, List.of(nodes), List.of()),
                MECHANICS);
    }

    private void enemies(EnemyMob... enemies) {
        this.context.enemies().setEnemies(enemies);
    }

    private static void tickThrough(ComposedTower<ScorcherTower> tower, int fromInclusive, int toInclusive) {
        for (int t = fromInclusive; t <= toInclusive; t++) {
            tower.doTick(t);
        }
    }

    /** Ticks {@code tower} on from {@code from} until {@code enemy} has taken {@code hits} hits; the last tick it took. */
    private static int tickUntilHits(ComposedTower<ScorcherTower> tower, int from, FakeEnemyMob enemy, int hits) {
        int t = from;
        while (enemy.hits().size() < hits) {
            assertThat(t - from).as("ticks waited").isLessThan(1000);
            tower.doTick(++t);
        }
        return t;
    }

    /** The fuel one tick of its stream pours into an enemy outside the Core, in damage units. */
    private static float perTick(ComposedTower<ScorcherTower> tower) {
        return tower.parts().published().stats().damage() / TickRate.TICKS_PER_SECOND;
    }

    /** How many ticks {@code a} lasts at {@code perSecond}. */
    private static float ticks(TowerStats stats, TowerStat a, TowerStat perSecond) {
        return stats.value(a) / stats.value(perSecond) * TickRate.TICKS_PER_SECOND;
    }

    /** How many ticks a full tank streams. */
    private static int streamTicks(ComposedTower<ScorcherTower> tower) {
        return (int) Math.ceil(ticks(tower.parts().published().stats(), TowerStat.TANK, TowerStat.FLOW));
    }

    /** How many ticks an empty tank takes to fill at no attack speed. */
    private static int refillTicks(ComposedTower<ScorcherTower> tower) {
        return (int) Math.ceil(ticks(tower.parts().published().stats(), TowerStat.TANK, TowerStat.REFILL));
    }

    private static List<Effect> poured(FakeEnemyMob enemy, EffectKind fire) {
        return enemy.appliedEffects().stream().filter(effect -> effect.kind() == fire).toList();
    }

    private static float fuelPoured(FakeEnemyMob enemy, EffectKind fire) {
        return (float) poured(enemy, fire).stream().mapToDouble(Effect::fuelLevel).sum();
    }

    @Test
    void aStreamPoursFlameIntoTheBurnOfAnEnemyInItsConeEveryTick() {
        ComposedTower<ScorcherTower> tower = this.tower();
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);

        tickThrough(tower, 1, 3);

        assertThat(poured(ahead, EffectKind.BURN)).hasSize(3)
                .allSatisfy(burn -> assertThat(burn.fuelLevel()).isCloseTo(perTick(tower), within(1f)));
    }

    @Test
    void aStreamSingesAnEnemyInItsConeWithOneShareForTheTowerOnceItsFirstTierIsOpen() {
        ComposedTower<ScorcherTower> tower = this.tower();
        tower.earnXp(60);
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);

        tickThrough(tower, 1, 3);

        assertThat(ahead.effectStacks(EffectKind.SINGED)).isEqualTo(1);
    }

    @Test
    void aStreamBurnsItsTankEmptyAtItsUseThenWaitsForItToRefill() {
        ComposedTower<ScorcherTower> tower = TowerFixtures.buffed(this.tower(), this.context,
                TowerModifiers.tank(20f).plus(TowerModifiers.flow(10f)).plus(TowerModifiers.refill(40f)));
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);
        int stream = streamTicks(tower);
        int refill = refillTicks(tower);

        tickThrough(tower, 1, stream + refill);
        int afterOneCycle = poured(ahead, EffectKind.BURN).size();
        tower.doTick(stream + refill + 1);

        assertThat(afterOneCycle).isEqualTo(stream);
        assertThat(poured(ahead, EffectKind.BURN)).hasSize(stream + 1);
    }

    @Test
    void aTankPoursTheSameFlameForItsOilThoughTheLastTickFindsTooLittle() {
        ComposedTower<ScorcherTower> tower = TowerFixtures.buffed(this.tower(), this.context, TowerModifiers.tank(1f));
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);
        TowerStats stats = tower.parts().published().stats();
        float ticksOfOil = ticks(stats, TowerStat.TANK, TowerStat.FLOW);
        assertThat(ticksOfOil).isNotEqualTo((float) streamTicks(tower));

        tickThrough(tower, 1, streamTicks(tower));

        assertThat(tower.kind().isStreaming()).isFalse();
        assertThat(fuelPoured(ahead, EffectKind.BURN)).isCloseTo(perTick(tower) * ticksOfOil, within(stats.damage() * 0.02f));
    }

    @Test
    void attackSpeedShortensTheRefillButNotTheStream() {
        ComposedTower<ScorcherTower> tower = TowerFixtures.buffed(this.tower(), this.context, TowerModifiers.attackSpeed(1f));
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);
        int stream = streamTicks(tower);

        tickThrough(tower, 1, stream + refillTicks(tower) / 2 + 1);

        assertThat(poured(ahead, EffectKind.BURN)).hasSize(stream + 1);
    }

    @Test
    void itsTankRunsFromFullToEmptyOverAStreamAndBackOverItsRefill() {
        ComposedTower<ScorcherTower> tower = this.tower();
        this.enemies(FakeEnemyMob.at(150, 112));
        int stream = streamTicks(tower);
        int refill = refillTicks(tower);
        TankLevel atFirst = tower.kind().tank();

        tickThrough(tower, 1, stream / 2);
        float midStream = tower.kind().tank().share();
        tickThrough(tower, stream / 2 + 1, stream);
        float justEnded = tower.kind().tank().share();
        tickThrough(tower, stream + 1, stream + refill / 2);
        float midRefill = tower.kind().tank().share();
        tickThrough(tower, stream + refill / 2 + 1, stream + refill);

        assertThat(atFirst.isFull()).isTrue();
        assertThat(midStream).isCloseTo(1f - (float) (stream / 2) / stream, within(1e-3f));
        assertThat(justEnded).isZero();
        assertThat(midRefill).isCloseTo((float) (refill / 2) / refill, within(1e-3f));
        assertThat(tower.kind().tank().isFull()).isTrue();
    }

    @Test
    void itsNozzleIsWideOnlyWhileItsConeIsWiderThanItsBase() {
        ComposedTower<ScorcherTower> bare = this.tower();
        ComposedTower<ScorcherTower> widened = TowerFixtures.buffed(TowerFixtures.scorcher(this.context, 6, 6),
                this.context, TowerFixtures.flat(TowerStat.CONE_WIDTH, 0.2f));
        ComposedTower<ScorcherTower> narrowed = TowerFixtures.buffed(TowerFixtures.scorcher(this.context, 9, 9),
                this.context, TowerFixtures.flat(TowerStat.CONE_WIDTH, -0.2f));

        assertThat(bare.kind().wideNozzle()).isFalse();
        assertThat(widened.kind().wideNozzle()).isTrue();
        assertThat(narrowed.kind().wideNozzle()).isFalse();
    }

    @Test
    void aWaveStartsOnAFullTankThoughTheLastWaveEndedOnAnEmptyOne() {
        ComposedTower<ScorcherTower> tower = this.tower();
        this.enemies(FakeEnemyMob.at(150, 112));
        int stream = streamTicks(tower);
        tickThrough(tower, 1, stream);
        FakeEnemyMob next = FakeEnemyMob.at(150, 112);
        tower.readyForWave();
        this.enemies(next);

        tower.doTick(stream + 1);

        assertThat(poured(next, EffectKind.BURN)).hasSize(1);
    }

    @Test
    void noStreamStartsWithoutAVisibleEnemyInRange() {
        ComposedTower<ScorcherTower> tower = this.tower();
        FakeEnemyMob ghost = FakeEnemyMob.ghostAt(150, 112);
        this.enemies(ghost);

        tickThrough(tower, 1, 10);

        assertThat(tower.kind().isStreaming()).isFalse();
        assertThat(ghost.appliedEffects()).isEmpty();
    }

    @Test
    void itLightsOnlyOnceAnEnemyIsInItsCone() {
        ComposedTower<ScorcherTower> tower = this.tower();
        FakeEnemyMob behind = FakeEnemyMob.at(74, 112);
        this.enemies(behind);

        tower.doTick(1);
        boolean litAtOnce = tower.kind().isStreaming();
        int tick = 1;
        while (!tower.kind().isStreaming() && tick < 100) {
            tower.doTick(++tick);
        }

        assertThat(litAtOnce).isFalse();
        assertThat(poured(behind, EffectKind.BURN)).hasSize(1);
    }

    @Test
    void aStreamPoursOnWhileItTurnsToTheNextEnemyInRange() {
        ComposedTower<ScorcherTower> tower = this.tower();
        this.enemies(FakeEnemyMob.at(150, 112));
        tickThrough(tower, 1, 2);
        FakeEnemyMob behind = FakeEnemyMob.at(74, 112);
        this.enemies(behind);

        tower.doTick(3);

        assertThat(tower.kind().isStreaming()).isTrue();
        assertThat(poured(behind, EffectKind.BURN)).isEmpty();
    }

    @Test
    void aHiddenEnemyInTheConeOfAStreamAtAVisibleOneBurnsToo() {
        ComposedTower<ScorcherTower> tower = this.tower();
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        FakeEnemyMob ghost = FakeEnemyMob.ghostAt(160, 114);
        this.enemies(ahead, ghost);

        tickThrough(tower, 1, 2);

        assertThat(poured(ghost, EffectKind.BURN)).hasSize(2);
    }

    @Test
    void anEnemyOutOfRangeTakesNoFlame() {
        ComposedTower<ScorcherTower> tower = this.tower();
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        FakeEnemyMob far = FakeEnemyMob.at(112 + tower.getRangeReal() + 10, 112);
        this.enemies(ahead, far);

        tickThrough(tower, 1, 5);

        assertThat(far.appliedEffects()).isEmpty();
    }

    @Test
    void aStreamWithNoVisibleEnemyLeftInRangeStopsAndKeepsItsOil() {
        ComposedTower<ScorcherTower> tower = this.tower();
        this.enemies(FakeEnemyMob.at(150, 112));
        tickThrough(tower, 1, 4);

        FakeEnemyMob ghost = FakeEnemyMob.ghostAt(150, 112);
        this.enemies(ghost);
        tower.doTick(5);

        assertThat(tower.kind().isStreaming()).isFalse();
        assertThat(ghost.appliedEffects()).isEmpty();
        assertThat(tower.kind().tank().share()).isBetween(0.5f, 0.99f);
    }

    @Test
    void aStoppedStreamLightsAgainOnlyOnceItsTankIsFull() {
        ComposedTower<ScorcherTower> tower = this.tower();
        this.enemies(FakeEnemyMob.at(150, 112));
        int pouring = 8;
        tickThrough(tower, 1, pouring);
        this.enemies();
        tower.doTick(pouring + 1);
        FakeEnemyMob next = FakeEnemyMob.at(150, 112);
        this.enemies(next);

        tower.doTick(pouring + 2);
        int beforeFull = poured(next, EffectKind.BURN).size();
        boolean full = tower.kind().tank().isFull();
        tickThrough(tower, pouring + 3, pouring + 2 + refillTicks(tower));

        assertThat(full).isFalse();
        assertThat(beforeFull).isZero();
        assertThat(poured(next, EffectKind.BURN)).isNotEmpty();
    }

    @Test
    void aStreamLeavesNoSingeBeforeItsFirstTierIsOpen() {
        ComposedTower<ScorcherTower> tower = this.tower();
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);

        tickThrough(tower, 1, 3);

        assertThat(ahead.effectStacks(EffectKind.SINGED)).isZero();
    }

    @Test
    void theCorePoursMoreIntoItsTargetThanTheConeDoesAwayFromIt() {
        ComposedTower<ScorcherTower> tower = this.tower(CORE);
        FakeEnemyMob target = FakeEnemyMob.at(150, 112);
        double off = Math.toRadians(20);
        FakeEnemyMob aside = FakeEnemyMob.at(112 + 50 * Math.cos(off), 112 + 50 * Math.sin(off));
        this.enemies(target, aside);

        tower.doTick(1);

        assertThat(fuelPoured(aside, EffectKind.BURN)).isCloseTo(perTick(tower), within(1f));
        assertThat(fuelPoured(target, EffectKind.BURN)).isGreaterThan(fuelPoured(aside, EffectKind.BURN) * 1.1f);
    }

    @Test
    void itsSheetShowsItsFlameAndWhatAWholeStreamGivesAnEnemy() {
        ComposedTower<ScorcherTower> tower = this.tower();
        float flame = DamageUnits.inPoints(tower.parts().published().stats().damage());
        float seconds = ticks(tower.parts().published().stats(), TowerStat.TANK, TowerStat.FLOW)
                / TickRate.TICKS_PER_SECOND;

        assertThat(rowValue(tower, TowerStatRow.FLAME)).isCloseTo(flame, within(1e-3f));
        assertThat(rowValue(tower, TowerStatRow.STREAM_FUEL)).isCloseTo(flame * seconds, within(1e-3f));
    }

    private static float rowValue(ComposedTower<ScorcherTower> tower, TowerStatRow row) {
        return tower.inspect().stats().stream().filter(line -> line.stat() == row).findFirst().orElseThrow()
                .breakdown().current();
    }

    @Test
    void itAppliesBurnAndOnceItsFirstTierIsOpenItsSingeOnceEachFromItself() {
        ComposedTower<ScorcherTower> tower = this.tower();
        assertThat(tower.applies()).extracting(AppliedEffect::term).containsExactly(EffectKind.BURN);

        tower.earnXp(60);

        assertThat(tower.applies()).extracting(AppliedEffect::term).containsExactly(EffectKind.BURN, EffectKind.SINGED);
        assertThat(tower.inspect().applies()).isEqualTo(tower.applies());
        assertThat(tower.applies().getFirst().sources()).hasSize(1);
        assertThat(tower.inspect().targeting()).isEqualTo("nearest");
    }

    static Stream<Arguments> fuelsAndTheirPools() {
        return Stream.of(Arguments.of(Optional.empty(), Optional.of(EffectKind.BURN)),
                Arguments.of(Optional.of(DAEMON), Optional.of(EffectKind.SOULFIRE)),
                Arguments.of(Optional.of(DRAGON), Optional.of(EffectKind.BURN)),
                Arguments.of(Optional.of(YETI), Optional.empty()));
    }

    @ParameterizedTest
    @MethodSource("fuelsAndTheirPools")
    void eachFuelPoursIntoItsOwnPoolOrNoneAtItsNodesFlowAndRefill(Optional<UpgradeNode> fuel,
                                                                  Optional<EffectKind> pool) {
        ComposedTower<ScorcherTower> tower = this.tower(fuel.map(node -> new UpgradeNode[]{FUEL, node})
                .orElse(new UpgradeNode[]{FUEL}));
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);
        TowerStats stats = tower.parts().published().stats();
        int stream = streamTicks(tower);
        int refill = refillTicks(tower);

        tickThrough(tower, 1, stream);
        boolean streamingAtItsEnd = tower.kind().isStreaming();
        tickThrough(tower, stream + 1, stream + refill);
        boolean litBeforeFull = tower.kind().isStreaming();
        tower.doTick(stream + refill + 1);

        assertThat(stats.value(TowerStat.FLOW)).isEqualTo(ScorcherTower.BASE.value(TowerStat.FLOW) + NODE_FLOW);
        assertThat(stats.value(TowerStat.REFILL)).isEqualTo(ScorcherTower.BASE.value(TowerStat.REFILL) + NODE_REFILL);
        assertThat(streamingAtItsEnd).isFalse();
        assertThat(litBeforeFull).isFalse();
        assertThat(tower.kind().isStreaming()).isTrue();
        for (EffectKind kind : List.of(EffectKind.BURN, EffectKind.SOULFIRE)) {
            assertThat(poured(ahead, kind)).hasSize(pool.filter(kind::equals).map(_ -> stream + 1).orElse(0));
        }
    }

    @Test
    void aColdPulseDealsWhatTheStreamPouredInItsTimeAsMagicAndChillsBuildingNoPoolAndRevealingNobody() {
        ComposedTower<ScorcherTower> tower = TowerFixtures.buffed(this.tower(YETI), this.context,
                TowerModifiers.damage(20f));
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        FakeEnemyMob ghost = FakeEnemyMob.ghostAt(160, 114);
        this.enemies(ahead, ghost);
        float flamePoints = DamageUnits.inPoints(tower.parts().published().stats().damage());

        int poured = tickUntilHits(tower, 0, ahead, 1);

        assertThat(poured).as("ticks one pulse gathers").isGreaterThan(1);
        for (FakeEnemyMob enemy : List.of(ahead, ghost)) {
            assertThat(enemy.hits()).singleElement().satisfies(hit -> {
                assertThat(hit.type()).isEqualTo(Damage.magic(1).type());
                assertThat(DamageUnits.inPoints(hit.amount())).isCloseTo(flamePoints * poured / TickRate.TICKS_PER_SECOND,
                        within(0.05f));
            });
            assertThat(enemy.hasEffect(EffectKind.CHILL)).isTrue();
            assertThat(enemy.appliedEffects()).extracting(Effect::kind)
                    .doesNotContain(EffectKind.BURN, EffectKind.SOULFIRE, EffectKind.REVEALED);
        }
    }

    static Stream<Arguments> poolFuels() {
        return Stream.of(Arguments.of(Optional.<UpgradeNode>empty(), EffectKind.BURN),
                Arguments.of(Optional.of(DAEMON), EffectKind.SOULFIRE));
    }

    @ParameterizedTest
    @MethodSource("poolFuels")
    void aPoolThatHoldsEnoughDazesOnceASecondAndOneBelowItDoesNot(Optional<UpgradeNode> fuel, EffectKind pool) {
        ComposedTower<ScorcherTower> tower = this.tower(fuel.map(node -> new UpgradeNode[]{HOT_POOL, node})
                .orElse(new UpgradeNode[]{HOT_POOL}));
        FakeEnemyMob hot = FakeEnemyMob.at(150, 112);
        FakeEnemyMob cool = FakeEnemyMob.at(160, 114);
        hot.applyEffect(poolOf(pool, HOT_POOL_POINTS));
        cool.applyEffect(poolOf(pool, HOT_POOL_POINTS / 2));
        this.enemies(hot, cool);
        int second = Math.round(TickRate.TICKS_PER_SECOND);

        tickThrough(tower, 1, second + 1);

        assertThat(poured(hot, EffectKind.DAZED)).hasSize(2);
        assertThat(poured(cool, EffectKind.DAZED)).isEmpty();
    }

    private static Effect poolOf(EffectKind pool, float points) {
        Damage fuel = Damage.magic(DamageUnits.ofPoints(points));
        return pool == EffectKind.SOULFIRE ? Effect.soulfire(fuel, DamageSink.none()) : Effect.burn(fuel, DamageSink.none());
    }

    @Test
    void armorAndPlatingFeedThePoolAShareForEachPoint() {
        ComposedTower<ScorcherTower> tower = this.tower(MELT);
        FakeEnemyMob light = FakeEnemyMob.at(150, 112);
        FakeEnemyMob armored = FakeEnemyMob.at(160, 114);
        armored.reportArmorAndPlating(50f);
        this.enemies(light, armored);

        tower.doTick(1);

        assertThat(fuelPoured(armored, EffectKind.BURN)).isCloseTo(fuelPoured(light, EffectKind.BURN) * 1.5f, within(1f));
    }

    @Test
    void coldSnapFreezesOnTheCountedPulseAndSharesTheCountWithAFrostGround() {
        ComposedTower<ScorcherTower> tower = this.tower(YETI, SNAP);
        FakeEnemyMob grounded = FakeEnemyMob.at(150, 112);
        FakeEnemyMob fresh = FakeEnemyMob.at(160, 114);
        ZonePulse ground = ZonePulse.of(0).withFreeze(EVERY_THIRD);
        for (int i = 0; i < EVERY_THIRD.pulses() - 1; i++) {
            ZoneEffects.touch(ZoneKind.FROST_GROUND, ground, ZoneOwner.nobody(), grounded);
        }
        this.enemies(grounded, fresh);

        int firstPulse = tickUntilHits(tower, 0, fresh, 1);
        boolean grounderFrozen = grounded.hasEffect(EffectKind.FREEZE);
        boolean freshFrozenAtFirst = fresh.hasEffect(EffectKind.FREEZE);
        tickUntilHits(tower, firstPulse, fresh, EVERY_THIRD.pulses());

        assertThat(grounderFrozen).isTrue();
        assertThat(freshFrozenAtFirst).isFalse();
        assertThat(fresh.hasEffect(EffectKind.FREEZE)).isTrue();
    }

    @Test
    void aDeeperSingeLeavesItsStacksInsteadOfOne() {
        ComposedTower<ScorcherTower> tower = this.tower(DEEP_SINGE);
        tower.earnXp(60);
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);

        tickThrough(tower, 1, 3);

        assertThat(ahead.effectStacks(EffectKind.SINGED)).isEqualTo(DEEP_STACKS);
    }

    /** A Dragon with a tank that outlasts every stretch. */
    private ComposedTower<ScorcherTower> dragon() {
        return TowerFixtures.buffed(this.tower(DRAGON), this.context, TowerModifiers.tank(1000f));
    }

    @Test
    void aHeldEnemyIsFedWhileTheStretchReachesItAndNoLongerOncePastTheLongestStretch() {
        ComposedTower<ScorcherTower> tower = this.dragon();
        float range = tower.getRangeReal();
        int stretch = STRETCH.ticks();
        FakeEnemyMob prey = FakeEnemyMob.at(150, 112);
        this.enemies(prey);
        tickThrough(tower, 1, 2);
        prey.moveTo(112 + range * (1 + STRETCH.reachTimes()) / 2, 112);

        tickThrough(tower, 3, 2 + stretch);
        int fedWhileHeld = poured(prey, EffectKind.BURN).size();
        boolean streamingWhileHeld = tower.kind().isStreaming();
        prey.moveTo(112 + range * STRETCH.reachTimes() + 10, 112);
        tickThrough(tower, 3 + stretch, 4 + stretch);

        assertThat(fedWhileHeld).isGreaterThan(2);
        assertThat(streamingWhileHeld).isTrue();
        assertThat(poured(prey, EffectKind.BURN)).hasSize(fedWhileHeld);
        assertThat(tower.kind().isStreaming()).isFalse();
    }

    static Stream<Arguments> waysToLoseThePrey() {
        return Stream.of(Arguments.of("dies", (Consumer<FakeEnemyMob>) FakeEnemyMob::invalidate),
                Arguments.of("hides", (Consumer<FakeEnemyMob>) FakeEnemyMob::hide));
    }

    @ParameterizedTest(name = "when its prey {0}")
    @MethodSource("waysToLoseThePrey")
    void theStretchedBreathSnapsBackAndTurnsToAnEnemyInReach(String way, Consumer<FakeEnemyMob> lose) {
        ComposedTower<ScorcherTower> tower = this.dragon();
        float range = tower.getRangeReal();
        int stretch = STRETCH.ticks();
        FakeEnemyMob prey = FakeEnemyMob.at(150, 112);
        FakeEnemyMob below = FakeEnemyMob.at(112, 112 + range * 0.8);
        this.enemies(prey, below);
        tickThrough(tower, 1, 2);
        prey.moveTo(112 + range * (1 + STRETCH.reachTimes()) / 2, 112);
        tickThrough(tower, 3, 2 + stretch);
        float stretched = tower.kind().streamReach();
        int fedBefore = poured(prey, EffectKind.BURN).size();

        lose.accept(prey);
        tickThrough(tower, 3 + stretch, 2 + 2 * stretch);

        assertThat(stretched).isGreaterThan(range);
        assertThat(tower.kind().streamReach()).isEqualTo(range);
        assertThat(tower.kind().isStreaming()).isTrue();
        assertThat(poured(prey, EffectKind.BURN)).hasSize(fedBefore);
        assertThat(poured(below, EffectKind.BURN)).isNotEmpty();
    }
}
