package td.spell;

import org.junit.jupiter.api.Test;
import td.cell.CellHighlight;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.ImmunityTrait;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeSpellCaster;
import td.fixtures.FakeTower;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.stat.EnemyStat;
import td.tower.ComposedTower;
import td.tower.Tower;
import td.tower.TowerStatRow;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MoraleSpellTest {

    private static final int CAST_TICK = 10;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final MoraleSpell morale = new MoraleSpell(this.world.enemies(), this.world.towers(), this.world::getBoard,
            () -> CAST_TICK);

    private DefinedEnemyMob nimble() {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("nimble").withAgility(50f));
    }

    private static SpellAim atCell(int cellX, int cellY) {
        return SpellAim.at(new Vec2(BoardFixtures.cellCenter(cellX), BoardFixtures.cellCenter(cellY)));
    }

    private static float fireRate(Tower tower) {
        return tower.inspect().stats().stream().filter(line -> line.stat() == TowerStatRow.FIRE_RATE).findFirst()
                .orElseThrow().current();
    }

    @Test
    void anEnemyHeldIsDazedTakenFirstAndCanNeitherHideNorDodgeForTheHold() {
        DefinedEnemyMob enemy = this.nimble();
        enemy.applyEffect(Effect.invisible(10 * MoraleSpell.HOLD_TICKS, DamageSink.none()));

        boolean cast = this.morale.cast(SpellAim.on(enemy));

        assertThat(cast).isTrue();
        assertThat(enemy.activeEffectKinds()).contains(EffectKind.DAZED, EffectKind.PRIORITY, EffectKind.REVEALED);
        assertThat(enemy.isHidden()).isFalse();
        assertThat(enemy.stats().value(EnemyStat.AGILITY)).isZero();
        EnemyFixtures.tickEnemies(this.world, 1, MoraleSpell.HOLD_TICKS + 1);
        assertThat(enemy.activeEffectKinds()).doesNotContain(EffectKind.DAZED, EffectKind.PRIORITY, EffectKind.REVEALED);
        assertThat(enemy.isHidden()).isTrue();
    }

    @Test
    void anEnemyThatShrugsOffADazeIsNotDazedButIsStillTakenFirstAndInSight() {
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("steady")
                .withAgility(50f).withTenacity(100f).withTraits(List.of(new ImmunityTrait(EffectKind.DAZED))));
        enemy.applyEffect(Effect.invisible(10 * MoraleSpell.HOLD_TICKS, DamageSink.none()));

        this.morale.cast(SpellAim.on(enemy));

        assertThat(enemy.activeEffectKinds()).doesNotContain(EffectKind.DAZED)
                .contains(EffectKind.PRIORITY, EffectKind.REVEALED);
        assertThat(enemy.isHidden()).isFalse();
    }

    @Test
    void aHiddenEnemyMayBeHeld() {
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 0);
        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));

        assertThat(this.morale.preview(SpellAim.on(enemy)).valid()).isTrue();
    }

    @Test
    void aTowerLiftedAttacksFasterForItsTimeAndNoLonger() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.world, 3, 3, UpgradeTree.none());
        this.world.towers().add(tower);
        tower.beginTick(CAST_TICK);
        float before = fireRate(tower);

        boolean cast = this.morale.cast(atCell(3, 3));
        float driven = fireRate(tower);
        tower.beginTick(CAST_TICK + MoraleSpell.HASTE_TICKS - 1);
        float late = fireRate(tower);
        tower.beginTick(CAST_TICK + MoraleSpell.HASTE_TICKS);

        assertThat(cast).isTrue();
        assertThat(driven).isGreaterThan(before);
        assertThat(late).isEqualTo(driven);
        assertThat(fireRate(tower)).isEqualTo(before);
    }

    @Test
    void aTowerThatNeverAttacksAndACellWithNobodyAreRefusedAndKeepTheStock() {
        this.world.towers().add(FakeTower.passive(this.world, 3, 3));

        boolean onPassive = this.morale.cast(atCell(3, 3));
        boolean onNobody = this.morale.cast(atCell(6, 6));

        assertThat(onPassive).isFalse();
        assertThat(onNobody).isFalse();
        assertThat(this.morale.stock()).isEqualTo(MoraleSpell.STOCK_AT_START);
    }

    @Test
    void theStockGrowsByARoundWonUpToItsCapAndIsSpentOnlyByACastThatLanded() {
        int atStart = this.morale.stock();
        this.morale.roundWon();
        int afterARound = this.morale.stock();
        for (int round = 0; round < MoraleSpell.MOST_STOCK; round++) {
            this.morale.roundWon();
        }
        int capped = this.morale.stock();
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(this.world, 100, 0);
        this.morale.cast(atCell(6, 6));
        int afterRefused = this.morale.stock();
        for (int cast = 0; cast < MoraleSpell.MOST_STOCK; cast++) {
            this.morale.cast(SpellAim.on(enemy));
        }
        boolean pastTheStock = this.morale.cast(SpellAim.on(enemy));

        assertThat(atStart).isEqualTo(MoraleSpell.STOCK_AT_START);
        assertThat(afterARound).isEqualTo(Math.min(MoraleSpell.MOST_STOCK, MoraleSpell.STOCK_AT_START + 1));
        assertThat(capped).isEqualTo(MoraleSpell.MOST_STOCK);
        assertThat(afterRefused).isEqualTo(MoraleSpell.MOST_STOCK);
        assertThat(pastTheStock).isFalse();
        assertThat(this.morale.stock()).isZero();
    }

    @Test
    void aLevelWithSpellsHasTheirSlotsFirstCountingTheStockAndOneWithoutHasNone() {
        PlayerSpells plain = this.world.spells();
        plain.publishBar(CellHighlight.none());
        List<SpellSource> none = plain.slots();
        this.world.installLevel(this.world.level().withSpells(LevelSpellSet.basic(LevelSpell.MORALE)));
        this.world.towers().add(FakeTower.casting(this.world, 2, 2, FakeSpellCaster.cooling(AimShape.CIRCLE, 200, 100)));

        plain.castDue(CAST_TICK, true, CellHighlight.none());
        plain.roundWon();
        plain.publishBar(CellHighlight.none());

        assertThat(none).isEmpty();
        assertThat(plain.slots()).first().isEqualTo(new SpellSource.OfLevel(LevelSpell.MORALE));
        assertThat(plain.slots()).hasSize(2);
        assertThat(plain.bar().slots().getFirst().ready()).as("the casts its stock holds")
                .isEqualTo(Math.min(MoraleSpell.MOST_STOCK, MoraleSpell.STOCK_AT_START + 1));
    }
}
