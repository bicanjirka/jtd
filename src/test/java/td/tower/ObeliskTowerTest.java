package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.Delivery;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.stat.TowerFreeze;
import td.term.TermText;
import td.tower.obelisk.ObeliskMechanic;
import td.tower.obelisk.ObeliskSpec;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.RuneStrike;
import td.tower.obelisk.ShadowHit;
import td.tower.obelisk.StoneLook;
import td.tower.obelisk.StoneSky;
import td.tower.obelisk.SunClock;
import td.tower.obelisk.SundialSpec;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ObeliskTowerTest {

    private static final int SECOND = Math.round(TickRate.TICKS_PER_SECOND);

    private static final int DAY = SunClock.DAY_TICKS;
    private static final float REACH_CELLS = 4f;
    private static final SundialSpec SUNDIAL = SundialSpec.turning(REACH_CELLS, 20f);

    private final GameWorld board = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);

    private ComposedTower<ObeliskTower> obelisk() {
        return TowerFixtures.obelisk(this.board, 5, 5);
    }

    /** An Obelisk at the same cell whose one owned node reshapes its spec by {@code refine}. */
    private ComposedTower<ObeliskTower> obeliskThat(UnaryOperator<ObeliskSpec> refine) {
        return TowerFixtures.obeliskBringing(this.board, 5, 5, () -> new SpecMechanic(refine));
    }

    /** An Obelisk whose field builds Toll. */
    private ComposedTower<ObeliskTower> obeliskThatTolls() {
        return this.obeliskThat(spec -> spec.withTollCap(ObeliskSpec.TOLL_CAP));
    }

    private ComposedTower<ObeliskTower> obeliskWithSundial() {
        return this.obeliskThat(spec -> spec.withSundial(SUNDIAL));
    }

    private void spawn(EnemyMob... enemies) {
        this.board.enemies().setEnemies(enemies);
    }

    /** Ticks every tower from {@code from} to {@code to}, then the effects of every enemy given, as the engine orders them. */
    private static void run(int from, int to, List<ComposedTower<ObeliskTower>> towers, FakeEnemyMob... enemies) {
        for (int t = from; t <= to; t++) {
            for (ComposedTower<ObeliskTower> tower : towers) {
                tower.doTick(t);
            }
            for (FakeEnemyMob enemy : enemies) {
                enemy.tickEffects();
            }
        }
    }

    private static List<Damage> hitsOf(FakeEnemyMob enemy, Delivery delivery) {
        List<Damage> hits = new ArrayList<>();
        List<AttackProfile> attackers = enemy.attackers();
        for (int i = 0; i < attackers.size(); i++) {
            if (attackers.get(i).delivery() == delivery) {
                hits.add(enemy.hits().get(i));
            }
        }
        return hits;
    }

    private static float dragOn(FakeEnemyMob enemy) {
        return enemy.activeEffects().stream().filter(effect -> effect.kind() == EffectKind.DRAGGED).findFirst()
                .map(Effect::slowStrength).orElse(0f);
    }

    private static long applied(FakeEnemyMob enemy, EffectKind kind) {
        return enemy.appliedEffects().stream().filter(effect -> effect.kind() == kind).count();
    }

    /** A cell's worth of board pixels times {@code cells}. */
    private static double cells(float cells) {
        return cells * BoardFixtures.SCALE;
    }

    @Test
    void theFieldHitsEveryEnemyInsideForMagicEveryTickHiddenOnesIncludedAndNoneOutside() {
        ComposedTower<ObeliskTower> tower = this.obelisk();
        FakeEnemyMob visible = FakeEnemyMob.at(tower.getX(), tower.getY());
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(tower.getX(), tower.getY());
        FakeEnemyMob outside = FakeEnemyMob.at(tower.getX() + cells(3f), tower.getY());
        this.spawn(visible, hidden, outside);

        tower.doTick(1);
        tower.doTick(2);

        Damage tick = Damage.magic(Math.round(tower.parts().published().stats().damage() / TickRate.TICKS_PER_SECOND));
        assertThat(visible.hits()).containsExactly(tick, tick);
        assertThat(hidden.hits()).containsExactly(tick, tick);
        assertThat(outside.hits()).isEmpty();
    }

    @Test
    void aChargeIsDealtByTheOneShotThatSpendsItThoughTwoShotsFallInOneTick() {
        ComposedTower<ObeliskTower> tower = TowerFixtures.buffed(this.obelisk(), this.board, TowerModifiers.attackSpeed(1f));
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(enemy);
        tower.doTick(1);
        int plain = tower.parts().published().stats().damage();
        tower.parts().statuses().grant(TowerStatus.nextShots(TowerTerm.HASTE, 1, TowerModifiers.damageTimes(3f)));
        int charged = tower.parts().published().stats().damage();

        tower.doTick(2);

        assertThat(enemy.hits()).containsExactly(perTick(plain), perTick(charged), perTick(plain));
    }

    private static Damage perTick(int damageASecond) {
        return Damage.magic(Math.round(damageASecond / TickRate.TICKS_PER_SECOND));
    }

    @Test
    void anEnemyInsideBuildsAStackOfTollEachPaceUpToTheFieldsCap() {
        ComposedTower<ObeliskTower> tower = this.obeliskThatTolls();
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(enemy);
        int pace = Math.round(tower.parts().published().stats().value(TowerStat.TOLL_PACE));

        run(1, pace, List.of(tower), enemy);
        int afterOnePace = enemy.effectStacks(EffectKind.TOLL);
        run(pace + 1, pace * (ObeliskSpec.TOLL_CAP + 3), List.of(tower), enemy);

        assertThat(afterOnePace).isEqualTo(1);
        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(ObeliskSpec.TOLL_CAP);
    }

    @Test
    void aQuickerTollPaceBuildsTheFirstStackSooner() {
        ComposedTower<ObeliskTower> plain = this.obeliskThatTolls();
        int pace = Math.round(plain.parts().published().stats().value(TowerStat.TOLL_PACE));
        ComposedTower<ObeliskTower> quick = TowerFixtures.buffed(this.obeliskThatTolls(), this.board,
                TowerModifiers.tollPace(-pace / 2));
        FakeEnemyMob enemy = FakeEnemyMob.at(quick.getX(), quick.getY());
        this.spawn(enemy);

        run(1, pace - pace / 2, List.of(quick), enemy);

        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(1);
    }

    @Test
    void twoFieldsOverAnEnemyBuildOneTollNotTwo() {
        ComposedTower<ObeliskTower> first = this.obeliskThatTolls();
        ComposedTower<ObeliskTower> second = this.obeliskThatTolls();
        FakeEnemyMob enemy = FakeEnemyMob.at(first.getX(), first.getY());
        this.spawn(enemy);
        int pace = Math.round(first.parts().published().stats().value(TowerStat.TOLL_PACE));

        run(1, pace, List.of(first, second), enemy);

        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(1);
    }

    @Test
    void aFieldThatBuildsNoTollLeavesItToTheOneThatDoes() {
        ComposedTower<ObeliskTower> plain = this.obeliskThat(UnaryOperator.identity());
        ComposedTower<ObeliskTower> quickButPlain = TowerFixtures.buffed(this.obeliskThat(UnaryOperator.identity()),
                this.board, TowerModifiers.tollPace(-SECOND / 2));
        FakeEnemyMob alone = FakeEnemyMob.at(plain.getX(), plain.getY());
        this.spawn(alone);
        run(1, 2 * SECOND, List.of(plain), alone);
        ComposedTower<ObeliskTower> tolls = this.obeliskThatTolls();
        int pace = Math.round(tolls.parts().published().stats().value(TowerStat.TOLL_PACE));
        FakeEnemyMob shared = FakeEnemyMob.at(plain.getX(), plain.getY());
        this.spawn(shared);

        run(1, pace, List.of(quickButPlain, tolls), shared);

        assertThat(alone.effectStacks(EffectKind.TOLL)).isZero();
        assertThat(shared.effectStacks(EffectKind.TOLL)).isEqualTo(1);
    }

    @Test
    void anEnemyWithNoTollIsDraggedByTheTowersDrag() {
        ComposedTower<ObeliskTower> plain = this.obelisk();
        ComposedTower<ObeliskTower> deeper = TowerFixtures.buffed(TowerFixtures.obelisk(this.board, 12, 12), this.board,
                TowerModifiers.drag(0.2f));
        FakeEnemyMob atPlain = FakeEnemyMob.at(plain.getX(), plain.getY());
        FakeEnemyMob atDeeper = FakeEnemyMob.at(deeper.getX(), deeper.getY());
        this.spawn(atPlain, atDeeper);

        plain.doTick(1);
        deeper.doTick(1);

        assertThat(dragOn(atDeeper) - dragOn(atPlain)).isCloseTo(0.2f, within(0.0001f));
    }

    @Test
    void theDragDeepensByItsShareForEveryStackOfToll() {
        ComposedTower<ObeliskTower> tower = this.obelisk();
        FakeEnemyMob fresh = FakeEnemyMob.at(tower.getX(), tower.getY());
        FakeEnemyMob tolled = FakeEnemyMob.at(tower.getX(), tower.getY());
        tolled.applyEffect(Effect.toll(3));
        this.spawn(fresh, tolled);

        tower.doTick(1);

        assertThat(dragOn(tolled) - dragOn(fresh))
                .isCloseTo(3 * tower.parts().published().stats().value(TowerStat.DRAG_PER_TOLL), within(0.0001f));
        assertThat(dragOn(fresh)).isPositive();
    }

    @Test
    void theDragNeverPassesItsLimitAtAnyToll() {
        ComposedTower<ObeliskTower> tower = TowerFixtures.buffed(this.obeliskThat(spec -> spec.withTollCap(
                ObeliskSpec.deepestToll())), this.board, TowerModifiers.drag(1f).plus(TowerModifiers.dragPerToll(1f)));
        List<FakeEnemyMob> enemies = IntStream.rangeClosed(0, ObeliskSpec.deepestToll()).mapToObj(stacks -> {
            FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
            if (stacks > 0) {
                enemy.applyEffect(Effect.toll(stacks));
            }
            return enemy;
        }).toList();
        this.spawn(enemies.toArray(EnemyMob[]::new));

        tower.doTick(1);

        assertThat(enemies).allSatisfy(enemy -> assertThat(dragOn(enemy)).isEqualTo(ObeliskSpec.DRAG_CAP));
    }

    @Test
    void aSilencingFieldSilencesEveryEnemyInsideAndNoOther() {
        ComposedTower<ObeliskTower> tower = this.obeliskThat(ObeliskSpec::withSilence);
        FakeEnemyMob inside = FakeEnemyMob.at(tower.getX(), tower.getY());
        FakeEnemyMob outside = FakeEnemyMob.at(tower.getX() + cells(3f), tower.getY());
        this.spawn(inside, outside);

        tower.doTick(1);

        assertThat(inside.hasEffect(EffectKind.SILENCED)).isTrue();
        assertThat(outside.hasEffect(EffectKind.SILENCED)).isFalse();
    }

    @Test
    void theShadowPassesEveryEnemyInItsReachOnceADayHiddenOnesTooWithAStackOfTollAndRevealsNobody() {
        ComposedTower<ObeliskTower> tower = this.obeliskWithSundial();
        List<FakeEnemyMob> around = IntStream.range(0, 4)
                .mapToObj(i -> FakeEnemyMob.at(tower.getX() + cells(2.5f) * Math.cos(i * Math.PI / 2),
                        tower.getY() + cells(2.5f) * Math.sin(i * Math.PI / 2)))
                .toList();
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(tower.getX() + cells(2f), tower.getY() + cells(1f));
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + cells(REACH_CELLS + 2f), tower.getY());
        List<FakeEnemyMob> struck = new ArrayList<>(around);
        struck.add(hidden);
        List<EnemyMob> all = new ArrayList<>(struck);
        all.add(far);
        this.spawn(all.toArray(EnemyMob[]::new));

        run(1, DAY, List.of(tower));

        assertThat(struck).allSatisfy(enemy -> {
            assertThat(hitsOf(enemy, Delivery.HIT)).hasSize(1);
            assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(1);
        });
        assertThat(hidden.hasEffect(EffectKind.REVEALED)).isFalse();
        assertThat(far.hits()).isEmpty();
    }

    @Test
    void theShadowCannotBeDodged() {
        GameWorld everyRollSucceeds = WorldFixtures.newWorldOnStraightPath(() -> 0.0);
        DefinedEnemyMob nimble = EnemyFixtures.liveMob(everyRollSucceeds,
                EnemyFixtures.simpleDefinition("nimble").withAgility(1000f));
        int health = nimble.getHealth();
        ComposedTower<ObeliskTower> tower = TowerFixtures.obeliskBringing(everyRollSucceeds,
                (int) (nimble.getX() / BoardFixtures.SCALE), (int) (nimble.getY() / BoardFixtures.SCALE) + 2,
                () -> new SpecMechanic(spec -> spec.withSundial(SUNDIAL)));

        for (int t = 1; t <= DAY; t++) {
            tower.doTick(t);
        }

        assertThat(nimble.getHealth()).isLessThan(health);
        assertThat(nimble.effectStacks(EffectKind.TOLL)).isEqualTo(1);
    }

    @Test
    void twoStonesUnderOneSkyGiveAnEnemyOneTollADayAndBothDealTheirHit() {
        ComposedTower<ObeliskTower> first = this.obeliskWithSundial();
        ComposedTower<ObeliskTower> second = this.obeliskWithSundial();
        FakeEnemyMob enemy = FakeEnemyMob.at(first.getX() + cells(2.5f), first.getY());
        this.spawn(enemy);

        run(1, DAY, List.of(first, second));
        int afterOneDay = enemy.tally(EffectKind.TOLL);
        int hitsInOneDay = hitsOf(enemy, Delivery.HIT).size();
        run(DAY + 1, 2 * DAY, List.of(first, second));

        assertThat(afterOneDay).isEqualTo(1);
        assertThat(hitsInOneDay).isEqualTo(2);
        assertThat(enemy.tally(EffectKind.TOLL)).isEqualTo(2);
        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(2);
    }

    @Test
    void theShadowsHeadingFollowsTheWavesTickAloneSoAFrozenOrQuickenedStoneStaysInStep() {
        ComposedTower<ObeliskTower> quick = TowerFixtures.buffed(this.obeliskWithSundial(), this.board,
                TowerModifiers.attackSpeed(1f));
        ComposedTower<ObeliskTower> frozen = TowerFixtures.obeliskBringing(this.board, 12, 12,
                () -> new SpecMechanic(spec -> spec.withSundial(SUNDIAL)));
        FakeEnemyMob nearQuick = FakeEnemyMob.at(quick.getX() + cells(2.5f), quick.getY());
        FakeEnemyMob nearFrozen = FakeEnemyMob.at(frozen.getX() + cells(2.5f), frozen.getY());
        this.spawn(nearQuick, nearFrozen);
        this.board.towerFreezes().freeze(frozen.origin(),
                TowerFreeze.onPicked(frozen.getX(), frozen.getY(), 0, DAY / 2));
        List<Integer> quickStruckOn = new ArrayList<>();
        List<Integer> frozenStruckOn = new ArrayList<>();

        for (int t = 1; t <= 2 * DAY; t++) {
            int quickHits = nearQuick.hits().size();
            int frozenHits = nearFrozen.hits().size();
            for (ComposedTower<ObeliskTower> tower : List.of(quick, frozen)) {
                tower.beginTick(t);
                tower.doTick(t);
            }
            if (nearQuick.hits().size() > quickHits) {
                quickStruckOn.add(t);
            }
            if (nearFrozen.hits().size() > frozenHits) {
                frozenStruckOn.add(t);
            }
        }

        assertThat(quickStruckOn).hasSize(2);
        assertThat(quickStruckOn.getLast() - quickStruckOn.getFirst()).isEqualTo(DAY);
        assertThat(quickStruckOn.getFirst()).isLessThan(DAY / 2);
        assertThat(frozenStruckOn).containsExactly(quickStruckOn.getLast());
        assertThat(frozen.kind().shadowRadians(2 * DAY, 0.5)).isEqualTo(quick.kind().shadowRadians(2 * DAY, 0.5));
    }

    @Test
    void theSunsTollPastTheTollTheShadowBuildsIsCountedButAddsNoStack() {
        ComposedTower<ObeliskTower> tower = this.obeliskWithSundial();
        FakeEnemyMob full = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        full.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP));
        int counted = full.tally(EffectKind.TOLL);
        this.spawn(full);

        run(1, DAY, List.of(tower));

        assertThat(full.effectStacks(EffectKind.TOLL)).isEqualTo(ObeliskSpec.TOLL_CAP);
        assertThat(full.tally(EffectKind.TOLL)).isEqualTo(counted + 1);
    }

    @Test
    void theTollAStoneHoldsFadesAtTheStonesStepOnceTheEnemyLeaves() {
        int slow = 3 * Effect.FADE_STEP_TICKS;
        ComposedTower<ObeliskTower> tower = this.obeliskThat(spec -> spec.withTollCap(ObeliskSpec.TOLL_CAP)
                .withFadeTicks(slow));
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(enemy);
        int pace = Math.round(tower.parts().published().stats().value(TowerStat.TOLL_PACE));
        run(1, 2 * pace, List.of(tower), enemy);
        int held = enemy.effectStacks(EffectKind.TOLL);
        enemy.moveTo(tower.getX() + cells(3f), tower.getY());

        run(2 * pace + 1, 2 * pace + slow - 1, List.of(tower), enemy);
        int beforeAStep = enemy.effectStacks(EffectKind.TOLL);
        run(2 * pace + slow, 2 * pace + slow, List.of(tower), enemy);

        assertThat(held).isEqualTo(2);
        assertThat(beforeAStep).isEqualTo(held);
        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(held - 1);
    }

    @Test
    void theShadowsHitGoesPastShields() {
        ComposedTower<ObeliskTower> tower = this.obeliskWithSundial();
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        this.spawn(enemy);

        run(1, DAY, List.of(tower));

        assertThat(enemy.attackers()).filteredOn(attacker -> attacker.delivery() == Delivery.HIT)
                .singleElement().satisfies(attacker -> assertThat(attacker.piercesShields()).isTrue());
    }

    /** Puts a stack of Toll on {@code enemy} after each tick of {@code towers}, from {@code from} to {@code to}: Toll from no stone. */
    private static void tollEveryTick(int from, int to, List<ComposedTower<ObeliskTower>> towers, FakeEnemyMob enemy) {
        for (int t = from; t <= to; t++) {
            for (ComposedTower<ObeliskTower> tower : towers) {
                tower.doTick(t);
            }
            enemy.applyEffect(Effect.toll(1));
        }
    }

    private ComposedTower<ObeliskTower> stoneBearing(int x, StoneLook rune, RuneStrike strike) {
        return TowerFixtures.obeliskBringing(this.board, x, 5, () -> new SpecMechanic(spec -> spec.withRune(rune, strike)));
    }

    @Test
    void theRuneStrikesOnEveryCountedTollOfItsStepFromAnySourceAlsoAtFullTollAndTakesNoTollAway() {
        ComposedTower<ObeliskTower> stone = this.stoneBearing(5, StoneLook.STILLNESS, RuneStrike.dazing(3));
        FakeEnemyMob full = FakeEnemyMob.at(stone.getX(), stone.getY());
        full.applyEffect(Effect.toll(ObeliskSpec.deepestToll()));
        this.spawn(full);

        tollEveryTick(1, 2 * StoneSky.TOLLS_PER_STRIKE + 1, List.of(stone), full);

        assertThat(applied(full, EffectKind.DAZED)).isEqualTo(2);
        assertThat(full.effectStacks(EffectKind.TOLL)).isEqualTo(ObeliskSpec.deepestToll());
    }

    @Test
    void twoStonesBearingOneRuneStrikeOnce() {
        ComposedTower<ObeliskTower> first = this.stoneBearing(5, StoneLook.STILLNESS, RuneStrike.dazing(3));
        ComposedTower<ObeliskTower> second = this.stoneBearing(6, StoneLook.STILLNESS, RuneStrike.dazing(3));
        FakeEnemyMob enemy = FakeEnemyMob.at((first.getX() + second.getX()) / 2, first.getY());
        this.spawn(enemy);

        tollEveryTick(1, StoneSky.TOLLS_PER_STRIKE + 1, List.of(first, second), enemy);

        assertThat(applied(enemy, EffectKind.DAZED)).isEqualTo(1);
    }

    @Test
    void twoRunesThatReachTheEnemyBothStrikeAndOneThatDoesNotReachItDoesNot() {
        ComposedTower<ObeliskTower> still = this.stoneBearing(5, StoneLook.STILLNESS, RuneStrike.dazing(3));
        ComposedTower<ObeliskTower> ages = this.stoneBearing(6, StoneLook.AGES, RuneStrike.aging(3));
        ComposedTower<ObeliskTower> far = this.stoneBearing(15, StoneLook.SHADOW, RuneStrike.shadowed(10f, 2, 3));
        FakeEnemyMob enemy = FakeEnemyMob.at((still.getX() + ages.getX()) / 2, still.getY());
        this.spawn(enemy);

        tollEveryTick(1, StoneSky.TOLLS_PER_STRIKE + 1, List.of(still, ages, far), enemy);

        assertThat(applied(enemy, EffectKind.DAZED)).isEqualTo(1);
        assertThat(applied(enemy, EffectKind.AGES)).isEqualTo(1);
        assertThat(applied(enemy, EffectKind.CRACKED)).isZero();
        assertThat(hitsOf(enemy, Delivery.HIT)).isEmpty();
    }

    @Test
    void theKnellStrikesEveryoneInTheFieldAtNoonAndLeavesTheCountAsItWas() {
        ComposedTower<ObeliskTower> stone = this.obeliskThat(spec -> spec.withRune(StoneLook.STILLNESS,
                RuneStrike.dazing(3)).withKnell());
        FakeEnemyMob first = FakeEnemyMob.at(stone.getX(), stone.getY());
        FakeEnemyMob second = FakeEnemyMob.at(stone.getX() + cells(0.5f), stone.getY());
        this.spawn(first, second);

        run(1, DAY - 1, List.of(stone), first, second);
        long beforeNoon = applied(first, EffectKind.DAZED);
        run(DAY, DAY, List.of(stone), first, second);

        assertThat(beforeNoon).isZero();
        assertThat(List.of(first, second)).allSatisfy(enemy -> {
            assertThat(applied(enemy, EffectKind.DAZED)).isEqualTo(1);
            assertThat(enemy.tally(EffectKind.TOLL)).isZero();
        });
    }

    @Test
    void twoKnellingStonesBearingOneRuneStrikeAnEnemyInBothFieldsOnceAtNoon() {
        UnaryOperator<ObeliskSpec> knelling = spec -> spec.withRune(StoneLook.STILLNESS, RuneStrike.dazing(3)).withKnell();
        ComposedTower<ObeliskTower> first = TowerFixtures.obeliskBringing(this.board, 5, 5, () -> new SpecMechanic(knelling));
        ComposedTower<ObeliskTower> second = TowerFixtures.obeliskBringing(this.board, 6, 5, () -> new SpecMechanic(knelling));
        FakeEnemyMob enemy = FakeEnemyMob.at((first.getX() + second.getX()) / 2, first.getY());
        this.spawn(enemy);

        run(1, DAY, List.of(first, second), enemy);

        assertThat(applied(enemy, EffectKind.DAZED)).isEqualTo(1);
    }

    @Test
    void underAgesWhatIsPutOnTheEnemyLastsLongerByTheShareItsTenacityGives() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath(() -> 0.5);
        DefinedEnemyMob mob = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("plain"));
        ComposedTower<ObeliskTower> stone = TowerFixtures.obeliskBringing(world, (int) (mob.getX() / BoardFixtures.SCALE),
                (int) (mob.getY() / BoardFixtures.SCALE), () -> new SpecMechanic(spec -> spec.withRune(StoneLook.AGES,
                        RuneStrike.aging(DAY)).withKnell()));
        for (int t = 1; t <= DAY; t++) {
            stone.doTick(t);
        }
        int authored = 100;

        mob.applyEffect(Effect.dazed(authored, DamageSink.none()));

        float tenacity = EffectKind.AGES.rule().perStack().get(EnemyStat.TENACITY).flat();
        assertThat(mob.hasEffect(EffectKind.AGES)).isTrue();
        assertThat(mob.activeEffects()).filteredOn(effect -> effect.kind() == EffectKind.DAZED).singleElement()
                .satisfies(daze -> assertThat(daze.remainingTicks())
                        .isEqualTo(Math.round(authored * StatCurves.durationFactor(tenacity))));
    }

    @Test
    void aShadowHitIsRememberedWithItsPlace() {
        ComposedTower<ObeliskTower> tower = this.obeliskWithSundial();
        FakeEnemyMob east = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        FakeEnemyMob northEast = FakeEnemyMob.at(tower.getX() + cells(2f), tower.getY() - cells(2f));
        this.spawn(east, northEast);

        run(1, DAY / 3, List.of(tower));
        List<ShadowHit> struck = tower.kind().shadowStrikes().recent();
        int lastStruck = struck.stream().mapToInt(ShadowHit::atTick).max().orElseThrow();
        this.spawn();
        run(DAY / 3 + 1, lastStruck + MomentMemory.TICKS, List.of(tower));

        assertThat(struck).extracting(ShadowHit::at).containsExactlyInAnyOrder(new Vec2(east.getX(), east.getY()),
                new Vec2(northEast.getX(), northEast.getY()));
        assertThat(struck).allSatisfy(hit -> assertThat(hit.atTick()).isBetween(1, DAY / 3));
        assertThat(tower.kind().shadowStrikes().recent()).isEmpty();
    }

    /** A mechanic that only reshapes the spec as the test says. */
    private record SpecMechanic(UnaryOperator<ObeliskSpec> refine) implements ObeliskMechanic {

        @Override
        public ObeliskSpec refineSpec(ObeliskSpec spec) {
            return this.refine.apply(spec);
        }

        @Override
        public TermText describe() {
            return TermText.of("reshapes the spec");
        }
    }
}
