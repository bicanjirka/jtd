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
import td.fixtures.FakeTerm;
import td.fixtures.FakeTower;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.stat.TowerFreeze;
import td.term.Term;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.TowerFactory;
import td.tower.spell.AimMark;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerSpellsTest {

    /** The source every fake tower is: a fake reports itself as one type. */
    private static final SpellSource SOURCE = new SpellSource.OfTower(TowerFactory.Type.SNIPER);
    /** The tick a cast lands on, where the tick plays no part. */
    private static final int TICK = 1;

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
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(castBefore).isFalse();
        assertThat(caster.casts()).singleElement().extracting(SpellAim::enemy).isEqualTo(Optional.of(enemy));
    }

    @Test
    void aCastWithNothingValidToLandOnSpendsNothingAndCountsARefusal() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.ENEMY, 0);
        this.built(caster, 2, 2);
        this.spells.publishBar(CellHighlight.none());

        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(caster.casts()).isEmpty();
        assertThat(caster.offer().ready()).isTrue();
        assertThat(this.slot().refusals()).isEqualTo(1);
    }

    @Test
    void aCastAtAPointLandsOnTheNearestEnemyTheSpellCanTakePassingOneItCannotThatIsNearer() {
        EnemyMob untakeable = this.enemy();
        EnemyMob takeable = this.enemy();
        for (int t = 1; t <= 3; t++) {
            takeable.doTick(t);
        }
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.ENEMY, 0).refusing(untakeable);
        this.built(caster, 2, 2);
        this.spells.publishBar(CellHighlight.none());

        this.spells.request(at(untakeable.position()));
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(caster.casts()).singleElement().extracting(SpellAim::enemy).isEqualTo(Optional.of(takeable));
    }

    @Test
    void anAimNearAnEnemyTakesItAndOneFurtherOffTakesNobody() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.ENEMY, 0);
        this.built(caster, 2, 2);
        EnemyMob enemy = this.enemy();
        double reach = UnitSnap.REACH_CELLS * BoardFixtures.SCALE + enemy.getBodyScale();
        Vec2 on = enemy.position();

        AimSight near = this.spells.sight(at(new Vec2(on.x() + reach - 1, on.y())), CellHighlight.none());
        AimSight far = this.spells.sight(at(new Vec2(on.x() + reach + 1, on.y())), CellHighlight.none());

        assertThat(near.valid()).isTrue();
        assertThat(far.valid()).isFalse();
        assertThat(far.marks()).noneMatch(AimMark::isUnit);
    }

    @Test
    void anAimNearOnlyAnEnemyTheSpellMayNotTakeShowsThatEnemyAndCastsNothing() {
        EnemyMob untakeable = this.enemy();
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.ENEMY, 0).refusing(untakeable);
        this.built(caster, 2, 2);

        AimSight sight = this.spells.sight(at(untakeable.position()), CellHighlight.none());
        this.spells.request(at(untakeable.position()));
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(sight.valid()).isFalse();
        assertThat(sight.marks()).containsExactly(new AimMark.Unit(untakeable));
        assertThat(caster.casts()).isEmpty();
    }

    @Test
    void aCastAskedForOutsideARunningRoundIsRefusedAndDroppedAndChangesNothingElse() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        this.built(caster, 2, 2);
        SpellBar.Slot before = this.slot();

        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(TICK, false, CellHighlight.none());
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(caster.casts()).isEmpty();
        assertThat(caster.offer().ready()).isTrue();
        assertThat(this.slot()).isEqualTo(before.withRefusals(before.refusals() + 1));
    }

    @Test
    void aFrozenTowerWhoseCooldownIsOverIsNotReadyAndRefusesACast() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        ComposedTower<FakeTower> tower = this.built(caster, 2, 2);
        this.world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, 0, 100));
        tower.beginTick(1);

        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(caster.casts()).isEmpty();
        assertThat(this.slot().state()).isEqualTo(SpellBar.State.WAITING);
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
        this.spells.castDue(TICK, true, CellHighlight.select(6, 2));
        boolean selectedCastFirst = selected.casts().size() == 1 && longest.casts().isEmpty();
        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(TICK, true, CellHighlight.none());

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
        this.spells.castDue(TICK, true, CellHighlight.none());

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
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(caster.casts().isEmpty()).isEqualTo(!valid);
    }

    @Test
    void aSpellThatTakesNoAimLandsAsAskedWithNoAim() {
        FakeSpellCaster global = FakeSpellCaster.readySince(AimShape.GLOBAL, 0);
        this.built(global, 2, 2);
        CastRequest noAim = new CastRequest(SOURCE, 0, new AimInput.None());

        boolean valid = this.spells.sight(noAim, CellHighlight.none()).valid();
        this.spells.request(noAim);
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(valid).isTrue();
        assertThat(global.casts()).hasSize(1);
    }

    @Test
    void whileTheRuleSaysSoAReadyTowerCastsAtItsOwnAimAndOtherwiseKeepsItsSpell() {
        SpellAim own = SpellAim.at(cell(8, 8));
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0).aimingItselfAt(own);
        this.built(caster, 2, 2);

        this.world.playtestRules().setSpellsCastThemselves(false);
        this.spells.castDue(TICK, true, CellHighlight.none());
        boolean castWhileOff = !caster.casts().isEmpty();
        this.world.playtestRules().setSpellsCastThemselves(true);
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(castWhileOff).isFalse();
        assertThat(caster.casts()).containsExactly(own);
    }

    @Test
    void aRestoreDropsACastAskedForBefore() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        this.built(caster, 2, 2);
        this.spells.publishBar(CellHighlight.none());

        this.spells.request(at(cell(8, 8)));
        this.spells.restore(0, 0);
        this.spells.castDue(TICK, true, CellHighlight.none());

        assertThat(caster.casts()).isEmpty();
    }

    @Test
    void theBarOpensWholeWithTheFirstSpellAndNoSlotMovesAsAnotherComes() {
        this.spells.publishBar(CellHighlight.none());
        SpellBar before = this.spells.bar();

        this.world.towers().add(FakeTower.casting(this.world, 2, 2, FakeSpellCaster.readySince(AimShape.CIRCLE, 0),
                TowerFactory.Type.BURST));
        this.spells.publishBar(CellHighlight.none());
        List<SpellBar.Slot> first = this.spells.bar().slots();
        this.built(FakeSpellCaster.readySince(AimShape.CIRCLE, 0), 4, 2);
        this.spells.publishBar(CellHighlight.none());

        assertThat(before.slots()).isEmpty();
        assertThat(first).hasSameSizeAs(TowerFactory.Type.values()).extracting(slot -> slot.source().key()).isSorted();
        assertThat(first).filteredOn(slot -> slot.state() != SpellBar.State.EMPTY).extracting(SpellBar.Slot::source)
                .containsExactly(new SpellSource.OfTower(TowerFactory.Type.BURST));
        assertThat(this.spells.bar().slots()).extracting(SpellBar.Slot::source)
                .containsExactlyElementsOf(first.stream().map(SpellBar.Slot::source).toList());
    }

    @Test
    void aLevelsSpellsStandBeforeEveryTowersInTheOrderOfTheirKeys() {
        LevelSpellSet given = LevelSpellSet.basic(LevelSpell.MORALE).withAdvanced(LevelSpell.BREACH, 1);

        List<SpellSource> row = SpellSource.inKeyOrder(given);

        assertThat(row).startsWith(new SpellSource.OfLevel(LevelSpell.MORALE), new SpellSource.OfLevel(LevelSpell.BREACH));
        assertThat(row).extracting(SpellSource::key).isSorted().doesNotHaveDuplicates();
    }

    @Test
    void anActWithOtherSpellsPutsThemInTheLastActsPlaceAndTheStockGoesOn() {
        this.world.installLevel(this.world.level().withSpells(LevelSpellSet.basic(LevelSpell.MORALE)));
        this.world.levelSpells().roundWon();
        this.spells.publishBar(CellHighlight.none());
        int stock = this.world.levelSpells().stock();
        List<SpellSource> towers = this.towerSources();

        this.world.installLevel(this.world.level().withSpells(LevelSpellSet.none().withAdvanced(LevelSpell.BREACH, 0)));
        this.spells.publishBar(CellHighlight.none());

        assertThat(this.spells.bar().slots().getFirst().source()).isEqualTo(new SpellSource.OfLevel(LevelSpell.BREACH));
        assertThat(this.towerSources()).isEqualTo(towers);
        assertThat(this.world.levelSpells().stock()).isEqualTo(stock);
    }

    private List<SpellSource> towerSources() {
        return this.spells.bar().slots().stream().map(SpellBar.Slot::source).skip(1).toList();
    }

    @Test
    void aSlotOffersTheSpellOfTheTowerThatWouldCastNextAndCountsTheReadyOnes() {
        Term next = new FakeTerm("spell.next", "Next", TermText.of("casts next"));
        this.built(FakeSpellCaster.cooling(AimShape.CIRCLE, 200, 100), 2, 2);
        this.built(FakeSpellCaster.readySince(AimShape.CIRCLE, 5), 4, 2);
        this.built(FakeSpellCaster.readySince(AimShape.ENEMY, 3).offering(next), 6, 2);

        SpellBar.Slot slot = this.slot();

        assertThat(slot.offering()).contains(new SpellBar.Offering(next, AimShape.ENEMY));
        assertThat(slot.ready()).isEqualTo(2);
        assertThat(slot.untilReady()).isEmpty();
    }

    @Test
    void withNoneReadyASlotOffersTheSpellOfTheTowerReadySoonestAndCountsItsWholeSecondsUp() {
        Term soonest = new FakeTerm("spell.soonest", "Soonest", TermText.of("ready first"));
        this.built(FakeSpellCaster.cooling(AimShape.CIRCLE, 100, 50), 2, 2);
        this.built(FakeSpellCaster.cooling(AimShape.ENEMY, 200, 41).offering(soonest), 4, 2);

        SpellBar.Slot slot = this.slot();

        assertThat(slot.offering()).contains(new SpellBar.Offering(soonest, AimShape.ENEMY));
        assertThat(slot.ready()).isZero();
        assertThat(slot.untilReady()).contains(new SpellBar.Wait(OptionalInt.of(3), 31));
    }

    @Test
    void aBarThatDidNotChangeIsPublishedAgainAsTheSameValue() {
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        this.built(caster, 2, 2);
        this.spells.publishBar(CellHighlight.none());
        SpellBar first = this.spells.bar();

        this.spells.publishBar(CellHighlight.none());
        SpellBar unchanged = this.spells.bar();
        this.spells.request(at(cell(8, 8)));
        this.spells.castDue(TICK, true, CellHighlight.none());
        this.spells.publishBar(CellHighlight.none());

        assertThat(unchanged).isSameAs(first);
        assertThat(this.spells.bar()).isNotSameAs(first);
        assertThat(this.spells.bar().slots().getFirst().ready()).isZero();
    }

    @Test
    void aSlotStaysEmptyOnceItsLastTowerIsSold() {
        ComposedTower<FakeTower> tower = this.built(FakeSpellCaster.cooling(AimShape.CIRCLE, 200, 100), 2, 2);
        this.spells.publishBar(CellHighlight.none());

        this.world.towers().sell(tower);

        assertThat(this.slot().state()).isEqualTo(SpellBar.State.EMPTY);
    }
}
