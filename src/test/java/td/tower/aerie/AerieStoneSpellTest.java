package td.tower.aerie;

import org.junit.jupiter.api.Test;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.BoardFixtures;
import td.fixtures.CooldownFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.FakeTerm;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.spell.AutoCaster;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.TowerModifiers;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

/**
 * What shortens the cooldown of a stone's spell, which stone its caster answers for, and what its ring does to whom it
 * passes, on a stone built here.
 */
class AerieStoneSpellTest {

    private static final int SCALE = BoardFixtures.SCALE;
    /** Well inside its range. */
    private static final int OUT = 2 * SCALE;
    private static final float COOLDOWN_SECONDS = 100f;
    private static final int RING_MISSILES = 7;
    private static final float SECOND_MISSILE_POINTS = 20f;
    private static final float RING_CELLS_PER_SECOND = 20f;
    private static final UpgradeNode STONE = UpgradeNode.of("test.stone", "Stone", 1)
            .withModifiers(TowerModifiers.secondMissileDamage(SECOND_MISSILE_POINTS));
    private static final MechanicCatalogue<AerieMechanic> MECHANICS = MechanicCatalogue.of(
            entry(STONE.id(), TestStone::new));

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private int tick = 1;

    private ComposedTower<AerieTower> tower() {
        ComposedTower<AerieTower> tower = TowerFixtures.aerieOwning(this.world, 3, 3, UpgradeTree.of(STONE),
                MECHANICS);
        tower.readyForWave();
        return tower;
    }

    /** Lands one missile on {@code enemy}, alone on the board. */
    private void landOn(ComposedTower<AerieTower> tower, FakeEnemyMob enemy) {
        CooldownFixtures.letRunWith(this.world, enemy);
        for (int i = 0; i < 200 && this.world.projectiles().getProjectiles().isEmpty(); i++) {
            tower.beginTick(this.tick);
            tower.doTick(this.tick++);
        }
        TowerFixtures.flyProjectilesToCompletion(this.world);
    }

    private FakeEnemyMob fresh(ComposedTower<AerieTower> tower) {
        return FakeEnemyMob.at(tower.getX() + OUT, tower.getY()).movingAt(1f);
    }

    @Test
    void eachEnemyItsMissilesFreezeShortensTheCooldownAndOneFrozenAlreadyDoesNot() {
        ComposedTower<AerieTower> tower = this.tower();
        // With no enemy out yet, it stands where it will start.
        tower.beginTick(this.tick);
        tower.doTick(this.tick++);
        int left = CooldownFixtures.of(tower).remainingTicks();
        int freezes = 3;
        for (int i = 0; i < freezes; i++) {
            this.landOn(tower, this.fresh(tower));
        }
        int afterNew = CooldownFixtures.workedOff(tower, left, this.tick - 2);
        FakeEnemyMob frozen = this.fresh(tower);
        frozen.applyEffect(Effect.freeze(100_000, DamageSink.none()));

        this.landOn(tower, frozen);

        assertThat(afterNew).isEqualTo(freezes * Cooldown.ticksOf(AerieSpells.FREEZE_SECONDS_OFF));
        assertThat(frozen.hits()).isNotEmpty();
        assertThat(CooldownFixtures.workedOff(tower, left, this.tick - 2)).isEqualTo(afterNew);
    }

    @Test
    void theEnemiesItsRingFreezesLeaveTheCooldownToItsTime() {
        ComposedTower<AerieTower> tower = this.tower();
        tower.readyAbilities();
        FakeEnemyMob[] outOfReach = {FakeEnemyMob.at(17 * SCALE, 17 * SCALE), FakeEnemyMob.at(17 * SCALE, 16 * SCALE)};
        CooldownFixtures.letRunWith(this.world, outOfReach);
        int castAt = this.tick;
        tower.beginTick(this.tick);
        tower.spellCaster().orElseThrow().cast(SpellAim.at(new Vec2(0, 0)));
        tower.doTick(this.tick++);

        for (int i = 0; i < 200 && !Stream.of(outOfReach).allMatch(enemy -> enemy.hasEffect(EffectKind.FREEZE)); i++) {
            tower.beginTick(this.tick);
            tower.doTick(this.tick++);
        }

        assertThat(outOfReach).allMatch(enemy -> enemy.hasEffect(EffectKind.FREEZE));
        assertThat(CooldownFixtures.workedOff(tower, this.tick - castAt)).isZero();
    }

    @Test
    void aCasterTakenBeforeTheStoneWentStillAnswersForItAndTheTowerHandsOutNone() {
        ComposedTower<AerieTower> tower = this.tower();
        tower.readyAbilities();
        SpellCaster caster = tower.spellCaster().orElseThrow();
        SpellOffer offered = caster.offer();

        tower.downgrade(STONE);

        assertThat(caster.offer()).isEqualTo(offered);
        assertThat(tower.spellCaster()).isEmpty();
    }

    @Test
    void theRingDealsItsRubyMissilesDamageAsMagicThenFreezesWithersAsLongAndUnravelsOnce() {
        ComposedTower<AerieTower> tower = this.tower();
        tower.readyAbilities();
        FakeEnemyMob passed = this.fresh(tower);
        EnemyFixtures.spawn(this.world, passed);

        for (int i = 0; i < 200 && !passed.hasEffect(EffectKind.FREEZE); i++) {
            tower.beginTick(this.tick);
            AutoCaster.castAtOwnAim(tower);
            tower.doTick(this.tick++);
        }

        assertThat(passed.hits()).hasSize(1);
        assertThat(passed.activeEffect(EffectKind.WITHERED).orElseThrow().remainingTicks())
                .isEqualTo(passed.activeEffect(EffectKind.FREEZE).orElseThrow().remainingTicks());
        assertThat(passed.effectStacks(EffectKind.UNRAVELED)).isEqualTo(1);

        TowerFixtures.flyProjectilesToCompletion(this.world);
        int plainMissile = passed.hits().get(1).amount();
        assertThat(passed.hits().getFirst().type()).isEqualTo(DamageType.MAGIC);
        assertThat(passed.hits().getFirst().amount())
                .isEqualTo(RING_MISSILES * (plainMissile + DamageUnits.ofPoints(SECOND_MISSILE_POINTS)));
    }

    /** A stone whose spell is a ring of {@link #RING_MISSILES}. */
    private static final class TestStone implements AerieMechanic {

        private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(Cooldown.of(
                new FakeTerm("fake.ring", "Ring", TermText.of("a fake spell")), COOLDOWN_SECONDS, TermText.of("work"))));

        @Override
        public Optional<SpellCooldown> cooldown() {
            return this.cooldown;
        }

        @Override
        public <R> Optional<R> spell(SpellActions<R> actions) {
            return Optional.of(actions.ring(RING_CELLS_PER_SECOND, RING_MISSILES));
        }

        @Override
        public TermText describe() {
            return TermText.of("a test stone");
        }
    }
}
