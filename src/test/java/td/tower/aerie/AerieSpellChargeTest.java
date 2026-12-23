package td.tower.aerie;

import org.junit.jupiter.api.Test;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeAbilityMechanic;
import td.fixtures.FakeEnemyMob;
import td.fixtures.FakeTerm;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.spell.AutoCaster;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.ability.Ability;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityCharge;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

/**
 * What charges a stone's spell, which stone its caster answers for, and what its ring does to whom it passes, on a stone
 * built here.
 */
class AerieSpellChargeTest {

    private static final int SCALE = BoardFixtures.SCALE;
    /** Well inside its range. */
    private static final int OUT = 2 * SCALE;
    private static final int FREEZES_PER_UNIT = 4;
    private static final float RING_POINTS = 37f;
    private static final float RING_CELLS_PER_SECOND = 20f;
    private static final UpgradeNode STONE = UpgradeNode.of("test.stone", "Stone", 1);
    private static final UpgradeNode LISTENING = UpgradeNode.of("test.listening", "Listening", 1);
    private static final MechanicCatalogue<AerieMechanic> MECHANICS = MechanicCatalogue.of(
            entry(STONE.id(), () -> new TestStone(false)),
            entry(LISTENING.id(), () -> new TestStone(true)));

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private int tick = 1;

    private ComposedTower<AerieTower> tower(UpgradeNode stone) {
        ComposedTower<AerieTower> tower = TowerFixtures.aerieOwning(this.world, 3, 3, UpgradeTree.of(stone),
                MECHANICS);
        tower.readyForWave();
        return tower;
    }

    private static float bar(ComposedTower<AerieTower> tower) {
        return tower.abilities().getFirst().bar().fill().inUnits();
    }

    /** Lands one missile on {@code enemy}, alone on the board. */
    private void landOn(ComposedTower<AerieTower> tower, FakeEnemyMob enemy) {
        EnemyFixtures.spawn(this.world, enemy);
        for (int i = 0; i < 200 && this.world.projectiles().getProjectiles().isEmpty(); i++) {
            tower.doTick(this.tick++);
        }
        TowerFixtures.flyProjectilesToCompletion(this.world);
    }

    private FakeEnemyMob fresh(ComposedTower<AerieTower> tower) {
        return FakeEnemyMob.at(tower.getX() + OUT, tower.getY()).movingAt(1f);
    }

    @Test
    void eachEnemyItsMissilesFreezeAnewChargesItsShareOfAUnitAndOneFrozenAlreadyNothing() {
        ComposedTower<AerieTower> tower = this.tower(STONE);
        int freezes = 3;
        for (int i = 0; i < freezes; i++) {
            this.landOn(tower, this.fresh(tower));
        }
        float afterNew = bar(tower);
        FakeEnemyMob frozen = this.fresh(tower);
        frozen.applyEffect(Effect.freeze(100_000, DamageSink.none()));

        this.landOn(tower, frozen);

        assertThat(afterNew).isCloseTo((float) freezes / FREEZES_PER_UNIT, within(0.001f));
        assertThat(frozen.hits()).isNotEmpty();
        assertThat(bar(tower)).isEqualTo(afterNew);
    }

    @Test
    void aSecondOfAlarmChargesWhatItsFreezesWorthOfFreezesDo() {
        ComposedTower<AerieTower> tower = this.tower(LISTENING);
        EnemyFixtures.spawn(this.world, FakeEnemyMob.at(17 * SCALE, 17 * SCALE).withDistanceToExit(SCALE));
        int second = Math.round(TickRate.TICKS_PER_SECOND);

        for (int i = 0; i < second; i++) {
            tower.doTick(this.tick++);
        }

        assertThat(tower.kind().alarmSounds()).isTrue();
        assertThat(bar(tower)).isCloseTo(AlarmMechanic.CHARGE_FREEZES / FREEZES_PER_UNIT, within(0.01f));
    }

    @Test
    void aCasterTakenBeforeTheStoneWentStillAnswersForItAndTheTowerHandsOutNone() {
        ComposedTower<AerieTower> tower = this.tower(STONE);
        tower.fillAbilityBars();
        SpellCaster caster = tower.spellCaster().orElseThrow();
        SpellOffer offered = caster.offer();

        tower.downgrade(STONE);

        assertThat(caster.offer()).isEqualTo(offered);
        assertThat(tower.spellCaster()).isEmpty();
    }

    @Test
    void theRingDealsItsMagicDamageThenFreezesWithersAsLongAndUnravelsOnce() {
        ComposedTower<AerieTower> tower = this.tower(STONE);
        tower.fillAbilityBars();
        FakeEnemyMob passed = this.fresh(tower);
        EnemyFixtures.spawn(this.world, passed);

        for (int i = 0; i < 200 && !passed.hasEffect(EffectKind.FREEZE); i++) {
            tower.beginTick(this.tick);
            AutoCaster.castAtOwnAim(tower);
            tower.doTick(this.tick++);
        }

        assertThat(passed.hits()).singleElement().satisfies(hit -> {
            assertThat(hit.amount()).isEqualTo(DamageUnits.ofPoints(RING_POINTS));
            assertThat(hit.type()).isEqualTo(DamageType.MAGIC);
        });
        assertThat(passed.activeEffect(EffectKind.WITHERED).orElseThrow().remainingTicks())
                .isEqualTo(passed.activeEffect(EffectKind.FREEZE).orElseThrow().remainingTicks());
        assertThat(passed.effectStacks(EffectKind.UNRAVELED)).isEqualTo(1);
    }

    /**
     * A stone whose bar, kept between waves, fills a unit for every {@link #FREEZES_PER_UNIT} freezes, that listens
     * for the Alarm when {@code listens}, and whose spell is a ring of {@link #RING_POINTS}.
     */
    private static final class TestStone implements AerieMechanic {

        private final boolean listens;
        private final Optional<AbilityCharge> ability = Optional.of(new AbilityCharge(Ability.of(
                new FakeTerm("fake.ring", "Ring", TermText.of("a fake spell")), FakeAbilityMechanic.SPARK,
                AbilityBar.CAPACITY).keptBetweenWaves().castByPlayer()));

        TestStone(boolean listens) {
            this.listens = listens;
        }

        @Override
        public AerieSpec refineSpec(AerieSpec spec) {
            AerieSpec charged = spec.chargedPer(FREEZES_PER_UNIT);
            return this.listens ? charged.withAlarm(1f) : charged;
        }

        @Override
        public Optional<AbilityCharge> ability() {
            return this.ability;
        }

        @Override
        public <R> Optional<R> spell(SpellActions<R> actions) {
            return Optional.of(actions.ring(RING_CELLS_PER_SECOND, RING_POINTS));
        }

        @Override
        public TermText describe() {
            return TermText.of("a test stone");
        }
    }
}
