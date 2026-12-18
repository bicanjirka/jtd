package td.tower;

import org.junit.jupiter.api.Test;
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
import td.tower.scorcher.CoreMechanic;
import td.tower.scorcher.HeatstrokeMechanic;
import td.tower.scorcher.MeltdownMechanic;
import td.tower.scorcher.OilLevel;
import td.tower.scorcher.OilMechanic;
import td.tower.scorcher.ScorcherMechanic;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.SingeMechanic;
import td.tower.scorcher.SoulfireMechanic;
import td.tower.scorcher.ThermalShockMechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Scorcher only feeds pools, so what it does shows as the effects it puts on enemies. */
class ScorcherTowerTest {

    private static final UpgradeNode CORE = UpgradeNode.of("test.core", "Core", 1);
    private static final UpgradeNode SOULFIRE = UpgradeNode.of("test.soulfire", "Soulfire", 1);
    private static final UpgradeNode THERMAL_SHOCK = UpgradeNode.of("test.thermal_shock", "Thermal Shock", 1);
    private static final UpgradeNode MELTDOWN = UpgradeNode.of("test.meltdown", "Meltdown", 1);
    private static final UpgradeNode HEATSTROKE = UpgradeNode.of("test.heatstroke", "Heatstroke", 1);
    /** Tier 0 and Tier I each bring a mechanic of their own, as a Scorcher's do; no tier gives a bonus. */
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open().withMechanics(),
            UpgradeTier.gated(60).withMechanics(),
            UpgradeTier.gated(120), UpgradeTier.gated(200), UpgradeTier.gated(500));
    private static final MechanicCatalogue<ScorcherMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), OilMechanic::new),
            entry(UpgradeTree.tierNodeId(1), SingeMechanic::new),
            entry(CORE.id(), CoreMechanic::new),
            entry(SOULFIRE.id(), SoulfireMechanic::new),
            entry(THERMAL_SHOCK.id(), ThermalShockMechanic::new),
            entry(MELTDOWN.id(), MeltdownMechanic::new),
            entry(HEATSTROKE.id(), HeatstrokeMechanic::new));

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
        return (int) Math.ceil(ticks(tower.parts().published().stats(), TowerStat.OIL_TANK, TowerStat.OIL_USE));
    }

    /** How many ticks an empty tank takes to fill at no attack speed. */
    private static int refillTicks(ComposedTower<ScorcherTower> tower) {
        return (int) Math.ceil(ticks(tower.parts().published().stats(), TowerStat.OIL_TANK, TowerStat.OIL_REFILL));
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
                TowerModifiers.oilTank(20f).plus(TowerModifiers.oilUse(10f)).plus(TowerModifiers.oilRefill(40f)));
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
        ComposedTower<ScorcherTower> tower = TowerFixtures.buffed(this.tower(), this.context, TowerModifiers.oilTank(1f));
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);
        TowerStats stats = tower.parts().published().stats();
        float ticksOfOil = ticks(stats, TowerStat.OIL_TANK, TowerStat.OIL_USE);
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
        OilLevel atFirst = tower.kind().oil();

        tickThrough(tower, 1, stream / 2);
        float midStream = tower.kind().oil().share();
        tickThrough(tower, stream / 2 + 1, stream);
        float justEnded = tower.kind().oil().share();
        tickThrough(tower, stream + 1, stream + refill / 2);
        float midRefill = tower.kind().oil().share();
        tickThrough(tower, stream + refill / 2 + 1, stream + refill);

        assertThat(atFirst.isFull()).isTrue();
        assertThat(midStream).isCloseTo(1f - (float) (stream / 2) / stream, within(1e-3f));
        assertThat(justEnded).isZero();
        assertThat(midRefill).isCloseTo((float) (refill / 2) / refill, within(1e-3f));
        assertThat(tower.kind().oil().isFull()).isTrue();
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
        assertThat(tower.kind().oil().share()).isBetween(0.5f, 0.99f);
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
        boolean full = tower.kind().oil().isFull();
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
    void soulfirePoursSoulfireInPlaceOfBurn() {
        ComposedTower<ScorcherTower> tower = this.tower(SOULFIRE);
        FakeEnemyMob ahead = FakeEnemyMob.at(150, 112);
        this.enemies(ahead);

        tower.doTick(1);

        assertThat(poured(ahead, EffectKind.SOULFIRE)).hasSize(1);
        assertThat(poured(ahead, EffectKind.BURN)).isEmpty();
    }

    @Test
    void thermalShockPoursMoreIntoAHeldEnemy() {
        ComposedTower<ScorcherTower> tower = this.tower(THERMAL_SHOCK);
        FakeEnemyMob held = FakeEnemyMob.at(150, 112);
        held.applyEffect(Effect.freeze(100, DamageSink.none()));
        FakeEnemyMob free = FakeEnemyMob.at(160, 114);
        this.enemies(held, free);

        tower.doTick(1);

        assertThat(fuelPoured(free, EffectKind.BURN)).isCloseTo(perTick(tower), within(1f));
        assertThat(fuelPoured(held, EffectKind.BURN)).isGreaterThan(fuelPoured(free, EffectKind.BURN) * 1.1f);
    }

    @Test
    void meltdownAddsAShareOfTheFuelForEachPointOfArmorAndPlating() {
        ComposedTower<ScorcherTower> tower = this.tower(MELTDOWN);
        FakeEnemyMob light = FakeEnemyMob.at(150, 112);
        FakeEnemyMob armored = FakeEnemyMob.at(160, 114);
        FakeEnemyMob heavier = FakeEnemyMob.at(165, 110);
        armored.reportArmorAndPlating(50f);
        heavier.reportArmorAndPlating(100f);
        this.enemies(light, armored, heavier);

        tower.doTick(1);

        float base = fuelPoured(light, EffectKind.BURN);
        float firstFifty = fuelPoured(armored, EffectKind.BURN) - base;
        assertThat(firstFifty).isPositive();
        assertThat(fuelPoured(heavier, EffectKind.BURN) - base).isCloseTo(2 * firstFifty, within(2f));
    }

    @Test
    void heatstrokeDazesAnEnemyWhoseBurnIsHotOnTheStreamsFirstTick() {
        ComposedTower<ScorcherTower> tower = this.tower(HEATSTROKE);
        FakeEnemyMob hot = FakeEnemyMob.at(150, 112);
        hot.applyEffect(Effect.burn(Damage.magic(DamageUnits.ofPoints(2 * HeatstrokeMechanic.HOT_FUEL_POINTS)),
                DamageSink.none()));
        this.enemies(hot);

        tower.doTick(1);

        assertThat(hot.hasEffect(EffectKind.DAZED)).isTrue();
    }

    @Test
    void aCoolBurnIsNotDazed() {
        ComposedTower<ScorcherTower> tower = this.tower(HEATSTROKE);
        FakeEnemyMob cool = FakeEnemyMob.at(150, 112);
        this.enemies(cool);

        tower.doTick(1);

        assertThat(cool.hasEffect(EffectKind.DAZED)).isFalse();
    }

    @Test
    void itsSheetShowsItsFlameAndWhatAWholeStreamGivesAnEnemy() {
        ComposedTower<ScorcherTower> tower = this.tower();
        float flame = DamageUnits.inPoints(tower.parts().published().stats().damage());
        float seconds = ticks(tower.parts().published().stats(), TowerStat.OIL_TANK, TowerStat.OIL_USE)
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
        assertThat(tower.applies().getFirst().sources()).hasSize(1);
        assertThat(tower.inspect().targeting()).isEqualTo("nearest");
    }
}
