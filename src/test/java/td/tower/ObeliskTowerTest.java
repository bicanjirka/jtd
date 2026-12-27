package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.damage.Delivery;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.stat.TowerFreeze;
import td.term.TermText;
import td.tower.obelisk.MoonSpec;
import td.tower.obelisk.ObeliskMechanic;
import td.tower.obelisk.ObeliskSpec;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.RuneStrike;
import td.tower.obelisk.ShadowHit;
import td.tower.obelisk.StoneLook;
import td.tower.obelisk.StoneSky;
import td.tower.obelisk.SunClock;
import td.tower.obelisk.SundialSpec;
import td.tower.obelisk.YesterdaySpec;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ObeliskTowerTest {

    private static final int SECOND = Math.round(TickRate.TICKS_PER_SECOND);

    private static final int DAY = SunClock.DAY_TICKS;
    private static final int TOLL_CAP = 3;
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
        return this.obeliskThat(spec -> spec.withTollCap(TOLL_CAP));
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
    void theFieldHitsEveryEnemyInsideForPhysicalPastArmorAndPlatingEveryTickHiddenOnesIncludedAndNoneOutside() {
        ComposedTower<ObeliskTower> tower = this.obelisk();
        FakeEnemyMob visible = FakeEnemyMob.at(tower.getX(), tower.getY());
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(tower.getX(), tower.getY());
        FakeEnemyMob outside = FakeEnemyMob.at(tower.getX() + cells(3f), tower.getY());
        this.spawn(visible, hidden, outside);

        tower.doTick(1);
        tower.doTick(2);

        Damage tick = Damage.physical(Math.round(tower.parts().published().stats().damage() / TickRate.TICKS_PER_SECOND));
        assertThat(visible.hits()).containsExactly(tick, tick);
        assertThat(hidden.hits()).containsExactly(tick, tick);
        assertThat(outside.hits()).isEmpty();
        assertThat(visible.attackers()).allMatch(dealtBy -> dealtBy.penetrate(DamageType.PHYSICAL, 50f) == 0f
                && dealtBy.penetrateFlatReduction(200f) == 0f);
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
        return Damage.physical(Math.round(damageASecond / TickRate.TICKS_PER_SECOND));
    }

    @Test
    void anEnemyInsideBuildsAStackOfTollEachPaceUpToTheFieldsCap() {
        ComposedTower<ObeliskTower> tower = this.obeliskThatTolls();
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(enemy);
        int pace = Math.round(tower.parts().published().stats().value(TowerStat.TOLL_PACE));

        run(1, pace, List.of(tower), enemy);
        int afterOnePace = enemy.effectStacks(EffectKind.TOLL);
        run(pace + 1, pace * (TOLL_CAP + 3), List.of(tower), enemy);

        assertThat(afterOnePace).isEqualTo(1);
        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(TOLL_CAP);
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
    void theDragStopsAtOneLimitShortOfAStandstillWhateverTheToll() {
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

        float limit = dragOn(enemies.getFirst());
        assertThat(limit).isBetween(0.01f, 0.99f);
        assertThat(enemies).allSatisfy(enemy -> assertThat(dragOn(enemy)).isEqualTo(limit));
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
        int deepest = ObeliskSpec.deepestToll();
        ComposedTower<ObeliskTower> tower = this.obeliskThat(spec -> spec.withSundial(SUNDIAL).withTollCap(deepest));
        FakeEnemyMob full = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        full.applyEffect(Effect.toll(deepest));
        int counted = full.tally(EffectKind.TOLL);
        this.spawn(full);

        run(1, DAY, List.of(tower));

        assertThat(full.effectStacks(EffectKind.TOLL)).isEqualTo(deepest);
        assertThat(full.tally(EffectKind.TOLL)).isEqualTo(counted + 1);
    }

    @Test
    void theTollAStoneHoldsFadesAtTheStonesStepOnceTheEnemyLeaves() {
        int slow = 3 * Effect.FADE_STEP_TICKS;
        ComposedTower<ObeliskTower> tower = this.obeliskThat(spec -> spec.withTollCap(TOLL_CAP)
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
    void aShadowStrikeDealsItsShadowDamagePutsOnItsCrackAndAsMuchSingeAndReportsTheKill() {
        float points = 12f;
        int stacks = 2;
        ComposedTower<ObeliskTower> stone = TowerFixtures.buffed(this.stoneBearing(5, StoneLook.SHADOW,
                RuneStrike.shadowed(points, stacks, 3 * SECOND)), this.board, TowerModifiers.attackSpeed(-1f));
        stone.parts().arming().bornWith(List.of(Proc.onKill(new ProcPayload.GrantStatus(
                TowerStatus.timed(TowerTerm.HASTE, TowerModifiers.critChance(0f), SECOND)))));
        FakeEnemyMob enemy = FakeEnemyMob.at(stone.getX(), stone.getY());
        this.spawn(enemy);
        tollEveryTick(1, StoneSky.TOLLS_PER_STRIKE, List.of(stone), enemy);
        enemy.dieOnAnyHit();

        stone.doTick(StoneSky.TOLLS_PER_STRIKE + 1);

        assertThat(hitsOf(enemy, Delivery.HIT)).containsExactly(Damage.magic(DamageUnits.ofPoints(points)));
        assertThat(enemy.effectStacks(EffectKind.CRACKED)).isEqualTo(stacks);
        assertThat(enemy.effectStacks(EffectKind.SINGED)).isEqualTo(stacks);
        assertThat(stone.parts().statuses().holds(TowerTerm.HASTE)).isTrue();
    }

    @Test
    void aStonesRuneReachesWhomItsStrikesWouldInItsFieldAndItsShadowsReachAndNobodyWhileItIsFrozen() {
        ComposedTower<ObeliskTower> stone = this.obeliskThat(spec -> spec.withSundial(SUNDIAL)
                .withRune(StoneLook.STILLNESS, RuneStrike.dazing(3)));
        FakeEnemyMob inField = FakeEnemyMob.ghostAt(stone.getX(), stone.getY());
        FakeEnemyMob inShadow = FakeEnemyMob.at(stone.getX() + cells(REACH_CELLS - 1f), stone.getY());
        FakeEnemyMob gone = FakeEnemyMob.at(stone.getX() + cells(REACH_CELLS - 1f), stone.getY() + cells(1f));
        gone.invalidate();
        FakeEnemyMob far = FakeEnemyMob.at(stone.getX() + cells(REACH_CELLS + 1f), stone.getY());
        this.spawn(inField, inShadow, gone, far);
        stone.beginTick(1);
        stone.doTick(1);
        List<EnemyMob> reached = new ArrayList<>();
        stone.kind().addRuneReached(reached);
        this.board.towerFreezes().freeze(stone.origin(), TowerFreeze.onPicked(stone.getX(), stone.getY(), 2, 3));

        stone.beginTick(2);
        stone.doTick(2);

        List<EnemyMob> reachedFrozen = new ArrayList<>();
        stone.kind().addRuneReached(reachedFrozen);
        assertThat(reached).containsOnly(inField, inShadow);
        assertThat(reachedFrozen).isEmpty();
    }

    @Test
    void theDragStaysOnAnEnemyThatLeftTheFieldForAsLongAsTheStoneSays() {
        int linger = 2 * SECOND;
        ComposedTower<ObeliskTower> stone = this.obeliskThat(spec -> spec.withDragLinger(linger));
        FakeEnemyMob enemy = FakeEnemyMob.at(stone.getX(), stone.getY());
        this.spawn(enemy);
        run(1, 1, List.of(stone), enemy);
        enemy.moveTo(stone.getX() + cells(3f), stone.getY());

        run(2, linger - 1, List.of(stone), enemy);
        float lingering = dragOn(enemy);
        run(linger, linger, List.of(stone), enemy);

        assertThat(lingering).isPositive();
        assertThat(dragOn(enemy)).isZero();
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
    void theShadowsStrikeAndTheKnellOfAWavesLastTickAreKeptPastItsEndAndForgottenInTime() {
        ComposedTower<ObeliskTower> stone = this.obeliskThat(spec -> spec.withSundial(SUNDIAL)
                .withRune(StoneLook.STILLNESS, RuneStrike.dazing(3)).withKnell());
        // Just past the bearing the shadow leaves at noon, so that it comes round to it as the day ends.
        FakeEnemyMob enemy = FakeEnemyMob.at(stone.getX() + cells(0.25f), stone.getY() + cells(0.43f));
        this.spawn(enemy);
        run(1, DAY, List.of(stone), enemy);
        List<ShadowHit> struck = stone.kind().shadowStrikes().recent();

        stone.endWave();
        this.spawn();
        List<ShadowHit> after = stone.kind().shadowStrikes().recent();
        OptionalInt sinceKnell = stone.kind().ticksSinceKnell(DAY);
        run(DAY + 1, DAY + MomentMemory.TICKS + 1, List.of(stone));

        assertThat(struck).isNotEmpty();
        assertThat(after).isEqualTo(struck);
        assertThat(sinceKnell).hasValue(0);
        assertThat(stone.kind().shadowStrikes().recent()).isEmpty();
        assertThat(stone.kind().ticksSinceKnell(DAY + MomentMemory.TICKS + 1)).isEmpty();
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
    void theMoonGivesItsLargerTollOnlyToAnEnemyThatCarriesRevealedAndTwoStonesGiveItOnceADay() {
        int revealedToll = 3;
        UnaryOperator<ObeliskSpec> moonlit = spec -> spec.withSundial(SUNDIAL).withMoon(MoonSpec.rising(revealedToll));
        ComposedTower<ObeliskTower> first = TowerFixtures.obeliskBringing(this.board, 5, 5, () -> new SpecMechanic(moonlit));
        ComposedTower<ObeliskTower> second = TowerFixtures.obeliskBringing(this.board, 5, 5, () -> new SpecMechanic(moonlit));
        FakeEnemyMob plain = FakeEnemyMob.at(first.getX() + cells(2.5f), first.getY());
        FakeEnemyMob revealed = FakeEnemyMob.at(first.getX(), first.getY() + cells(2.5f));
        revealed.applyEffect(Effect.revealed(2 * DAY, DamageSink.none()));
        this.spawn(plain, revealed);

        run(1, DAY, List.of(first, second));

        assertThat(plain.tally(EffectKind.TOLL)).isEqualTo(2);
        assertThat(revealed.tally(EffectKind.TOLL)).isEqualTo(1 + revealedToll);
        assertThat(List.of(plain, revealed)).allSatisfy(enemy -> assertThat(hitsOf(enemy, Delivery.HIT)).hasSize(4));
    }

    /** A stone with the Sundial whose sun runs backward on the first day of every {@code every}, as {@code yesterday} puts back. */
    private ComposedTower<ObeliskTower> stoneTurningBack(int every, int stepTicks, int mostTicks) {
        return this.obeliskThat(spec -> spec.withSundial(SUNDIAL)
                .withYesterday(YesterdaySpec.every(every, every - 1, stepTicks, mostTicks)));
    }

    @Test
    void onABackwardDayTheSunsShadowPutsEachEnemyItPassesBackByItsTollUpToTheMostAndOnNoOtherDay() {
        int step = 10;
        int most = 3 * step;
        ComposedTower<ObeliskTower> tower = this.stoneTurningBack(3, step, most);
        FakeEnemyMob light = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        light.applyEffect(Effect.toll(1));
        FakeEnemyMob heavy = FakeEnemyMob.at(tower.getX(), tower.getY() - cells(2.5f));
        heavy.applyEffect(Effect.toll(most / step + 1));
        this.spawn(light, heavy);

        run(1, 3 * DAY, List.of(tower));

        assertThat(light.setBacks()).containsExactly(2 * step);
        assertThat(heavy.setBacks()).containsExactly(most);
        assertThat(List.of(light, heavy)).allSatisfy(enemy -> assertThat(hitsOf(enemy, Delivery.HIT)).hasSize(3));
    }

    @Test
    void twoStonesPutAnEnemyBackOnceOnABackwardDayAndNeverABoss() {
        ComposedTower<ObeliskTower> first = this.stoneTurningBack(3, 10, 100);
        ComposedTower<ObeliskTower> second = this.stoneTurningBack(3, 10, 100);
        FakeEnemyMob grunt = FakeEnemyMob.at(first.getX() + cells(2.5f), first.getY());
        FakeEnemyMob boss = FakeEnemyMob.at(first.getX(), first.getY() + cells(2.5f)).ranked(Rank.BOSS);
        this.spawn(grunt, boss);

        run(1, DAY, List.of(first, second));

        assertThat(grunt.setBacks()).hasSize(1);
        assertThat(boss.setBacks()).isEmpty();
    }

    @Test
    void theMoonsTollOnAnEnemyNearlyFullIsCountedWholeAndItsRuneStrikesAsTheCountSays() {
        int cap = ObeliskSpec.deepestToll() - 1;
        int moonToll = 2 * StoneSky.TOLLS_PER_STRIKE;
        ComposedTower<ObeliskTower> stone = this.obeliskThat(spec -> spec.withTollCap(cap).withSundial(SUNDIAL)
                .withMoon(MoonSpec.rising(moonToll)).withRune(StoneLook.STILLNESS, RuneStrike.dazing(3)));
        FakeEnemyMob enemy = FakeEnemyMob.at(stone.getX() + cells(2.5f), stone.getY());
        enemy.applyEffect(Effect.toll(cap - 1));
        enemy.applyEffect(Effect.revealed(2 * DAY, DamageSink.none()));
        int before = enemy.tally(EffectKind.TOLL);
        this.spawn(enemy);

        run(1, DAY, List.of(stone));

        int after = enemy.tally(EffectKind.TOLL);
        assertThat(after - before).isEqualTo(1 + moonToll);
        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(cap);
        assertThat(applied(enemy, EffectKind.DAZED))
                .isEqualTo(after / StoneSky.TOLLS_PER_STRIKE - before / StoneSky.TOLLS_PER_STRIKE);
    }

    @Test
    void acrossATurnIntoABackwardDayAndOutOfItEachShadowPassesAnEnemyNearItsNoonOnceADayWithOneTollADay() {
        int moonToll = 3;
        YesterdaySpec secondDayBack = YesterdaySpec.every(3, 1, 0, 0);
        ComposedTower<ObeliskTower> stone = this.obeliskThat(spec -> spec.withSundial(SUNDIAL)
                .withMoon(MoonSpec.rising(moonToll)).withYesterday(secondDayBack));
        double noon = SunClock.radiansAt(0, false);
        double step = 2 * Math.PI / DAY;
        List<FakeEnemyMob> nearNoon = new ArrayList<>();
        for (double shadowsNoon : List.of(noon, noon + Math.PI)) {
            for (double steps : List.of(-1.0, -0.5, 0.0, 0.5, 1.0)) {
                double bearing = shadowsNoon + steps * step;
                FakeEnemyMob enemy = FakeEnemyMob.at(stone.getX() + cells(2.5f) * Math.cos(bearing),
                        stone.getY() + cells(2.5f) * Math.sin(bearing));
                enemy.applyEffect(Effect.revealed(4 * DAY, DamageSink.none()));
                nearNoon.add(enemy);
            }
        }
        this.spawn(nearNoon.toArray(EnemyMob[]::new));
        List<List<Integer>> hitsByDay = new ArrayList<>();
        List<List<Integer>> tollByDay = new ArrayList<>();

        for (int day = 0; day < 3; day++) {
            List<Integer> hitsBefore = nearNoon.stream().map(enemy -> hitsOf(enemy, Delivery.HIT).size()).toList();
            List<Integer> tollBefore = nearNoon.stream().map(enemy -> enemy.tally(EffectKind.TOLL)).toList();
            run(day * DAY + 1, (day + 1) * DAY, List.of(stone));
            hitsByDay.add(IntStream.range(0, nearNoon.size())
                    .mapToObj(i -> hitsOf(nearNoon.get(i), Delivery.HIT).size() - hitsBefore.get(i)).toList());
            tollByDay.add(IntStream.range(0, nearNoon.size())
                    .mapToObj(i -> nearNoon.get(i).tally(EffectKind.TOLL) - tollBefore.get(i)).toList());
        }

        assertThat(IntStream.range(0, 3).mapToObj(secondDayBack::runsBackward)).containsExactly(false, true, false);
        assertThat(hitsByDay).allSatisfy(day -> assertThat(day).containsOnly(2));
        assertThat(tollByDay).allSatisfy(day -> assertThat(day).containsOnly(1 + moonToll));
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
