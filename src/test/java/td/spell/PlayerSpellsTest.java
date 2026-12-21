package td.spell;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import td.cell.CellHighlight;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeSpellCaster;
import td.fixtures.FakeTower;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.save.SpellsSave;
import td.stat.TowerFreeze;
import td.tower.ComposedTower;
import td.tower.TowerFactory;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.world.GameWorld;

import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerSpellsTest {

    /** The source every fake tower is: a fake reports itself as one type. */
    private static final SpellSource SOURCE = new SpellSource.OfTower(TowerFactory.Type.SNIPER);

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final PlayerSpells spells = this.world.spells();

    private ComposedTower<FakeTower> built(FakeSpellCaster caster, int cellX, int cellY) {
        ComposedTower<FakeTower> tower = FakeTower.casting(this.world, cellX, cellY, caster);
        this.world.towers().add(tower);
        return tower;
    }

    /** An enemy where the path starts, far from every cell a test aims at when it aims at nobody. */
    private EnemyMob enemy() {
        return EnemyFixtures.plainMob(this.world, 100, 0);
    }

    private static CastRequest at(Vec2 point) {
        return new CastRequest(SOURCE, 0, new AimInput.AtPoint(point));
    }

    private static Vec2 cell(int cellX, int cellY) {
        return new Vec2(BoardFixtures.cellCenter(cellX), BoardFixtures.cellCenter(cellY));
    }

    private SpellBar.Slot slot() {
        this.spells.publishBar(CellHighlight.none());
        return this.spells.bar().slots().getFirst();
    }

    @Test
    void aCastAskedForLandsOnTheNextTickOfARunningRoundAndNotBefore() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.ENEMY, 0);
        this.built(caster, 2, 2);
        EnemyMob enemy = this.enemy();
        this.spells.publishBar(CellHighlight.none());

        this.spells.request(at(enemy.position()));
        boolean castBefore = !caster.casts().isEmpty();
        this.spells.castDue(true, CellHighlight.none());

        assertThat(castBefore).isFalse();
        assertThat(caster.casts()).singleElement().extracting(SpellAim::enemy).isEqualTo(Optional.of(enemy));
    }

    @Test
    void aCastWithNothingValidToLandOnSpendsNothingAndCountsARefusal() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.ENEMY, 0);
        this.built(caster, 2, 2);
        this.spells.publishBar(CellHighlight.none());

        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(true, CellHighlight.none());

        assertThat(caster.casts()).isEmpty();
        assertThat(caster.offer().ready()).isTrue();
        assertThat(this.slot().refusals()).isEqualTo(1);
    }

    @Test
    void aCastAskedForOutsideARunningRoundIsDroppedNotKept() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        this.built(caster, 2, 2);
        this.spells.publishBar(CellHighlight.none());

        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(false, CellHighlight.none());
        this.spells.castDue(true, CellHighlight.none());

        assertThat(caster.casts()).isEmpty();
        assertThat(this.slot().refusals()).isZero();
    }

    @Test
    void aFrozenTowerHoldingAChargeIsNotReadyAndRefusesACast() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        ComposedTower<FakeTower> tower = this.built(caster, 2, 2);
        this.world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, 0, 100));
        tower.beginTick(1);

        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(true, CellHighlight.none());

        assertThat(caster.casts()).isEmpty();
        assertThat(this.slot().state()).isEqualTo(SpellBar.State.CHARGING);
    }

    @Test
    void theSelectedReadyTowerCastsFirstElseTheOneReadyLongest() {
        FakeSpellCaster latest = FakeSpellCaster.readySince(AimShape.CIRCLE, 5);
        FakeSpellCaster longest = FakeSpellCaster.readySince(AimShape.CIRCLE, 3);
        FakeSpellCaster selected = FakeSpellCaster.readySince(AimShape.CIRCLE, 4);
        this.built(latest, 2, 2);
        this.built(longest, 4, 2);
        this.built(selected, 6, 2);

        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(true, CellHighlight.select(6, 2));
        boolean selectedCastFirst = selected.casts().size() == 1 && longest.casts().isEmpty();
        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(true, CellHighlight.none());

        assertThat(selectedCastFirst).isTrue();
        assertThat(longest.casts()).hasSize(1);
        assertThat(latest.casts()).isEmpty();
    }

    @Test
    void aSkipPassesToTheNextReadyTowerInCastingOrder() {
        FakeSpellCaster first = FakeSpellCaster.readySince(AimShape.CIRCLE, 3);
        FakeSpellCaster second = FakeSpellCaster.readySince(AimShape.CIRCLE, 4);
        this.built(first, 2, 2);
        this.built(second, 4, 2);

        this.spells.request(new CastRequest(SOURCE, 1, new AimInput.AtPoint(cell(8, 8))));
        this.spells.castDue(true, CellHighlight.none());

        assertThat(first.casts()).isEmpty();
        assertThat(second.casts()).hasSize(1);
    }

    /** Where a test aims: at an enemy, at nobody on the board, or off it. */
    private enum Where {
        ON_ENEMY, ON_NOBODY, OFF_BOARD
    }

    static Stream<Arguments> aims() {
        return Stream.of(AimShape.ENEMY, AimShape.CIRCLE, AimShape.LINE_FROM_CASTER)
                .flatMap(shape -> Stream.of(Where.values()).map(where -> Arguments.of(shape, where)));
    }

    @ParameterizedTest
    @MethodSource("aims")
    void whatTheSightCallsValidIsWhatACastLands(AimShape shape, Where where) {
        FakeSpellCaster caster = FakeSpellCaster.readySince(shape, 0);
        this.built(caster, 2, 2);
        EnemyMob enemy = this.enemy();
        Vec2 point = switch (where) {
            case ON_ENEMY -> enemy.position();
            case ON_NOBODY -> cell(8, 8);
            case OFF_BOARD -> new Vec2(-BoardFixtures.SCALE, BoardFixtures.cellCenter(2));
        };

        boolean valid = this.spells.sight(at(point), CellHighlight.none()).valid();
        this.spells.request(at(point));
        this.spells.castDue(true, CellHighlight.none());

        assertThat(caster.casts().isEmpty()).isEqualTo(!valid);
    }

    @Test
    void whileTheRuleSaysSoAReadyTowerCastsAtItsOwnAimAndOtherwiseHoldsItsCharge() {
        SpellAim own = SpellAim.at(cell(8, 8));
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0).aimingItselfAt(own);
        this.built(caster, 2, 2);

        this.world.playtestRules().setSpellsCastThemselves(false);
        this.spells.castDue(true, CellHighlight.none());
        boolean castWhileOff = !caster.casts().isEmpty();
        this.world.playtestRules().setSpellsCastThemselves(true);
        this.spells.castDue(true, CellHighlight.none());

        assertThat(castWhileOff).isFalse();
        assertThat(caster.casts()).containsExactly(own);
    }

    @Test
    void aRestorePutsTheSlotsBackAndDropsACastAskedForBefore() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        this.built(caster, 2, 2);
        this.spells.publishBar(CellHighlight.none());
        SpellsSave saved = this.spells.save();

        this.spells.request(at(cell(8, 8)));
        this.spells.restore(saved);
        this.spells.castDue(true, CellHighlight.none());

        assertThat(saved.slots()).containsExactly(SOURCE.word());
        assertThat(this.spells.save()).isEqualTo(saved);
        assertThat(caster.casts()).isEmpty();
    }

    @Test
    void aSlotStaysEmptyOnceItsLastTowerIsSold() {
        ComposedTower<FakeTower> tower = this.built(FakeSpellCaster.charging(AimShape.CIRCLE), 2, 2);
        this.spells.publishBar(CellHighlight.none());

        this.world.towers().sell(tower);

        assertThat(this.slot().state()).isEqualTo(SpellBar.State.EMPTY);
    }
}
