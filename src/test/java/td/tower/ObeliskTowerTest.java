package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.Delivery;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.term.TermText;
import td.tower.obelisk.GravitySpec;
import td.tower.obelisk.ObeliskMechanic;
import td.tower.obelisk.ObeliskSpec;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.ShadowHit;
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

    private static final int TURN = SECOND;
    private static final int PERIOD = 3 * SECOND;
    private static final float REACH_CELLS = 4f;
    private static final SundialSpec SUNDIAL = SundialSpec.turning(PERIOD, TURN, REACH_CELLS, 20f);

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
    void theDragStopsAtTheFieldsCapAndARaisedCapLetsItGoDeeper() {
        ComposedTower<ObeliskTower> plain = TowerFixtures.buffed(this.obelisk(), this.board, TowerModifiers.dragPerToll(1f));
        ComposedTower<ObeliskTower> raised = TowerFixtures.buffed(TowerFixtures.obeliskBringing(this.board, 12, 12,
                () -> new SpecMechanic(spec -> spec.withDragCap(0.9f))), this.board, TowerModifiers.dragPerToll(1f));
        FakeEnemyMob atPlain = FakeEnemyMob.at(plain.getX(), plain.getY());
        FakeEnemyMob atRaised = FakeEnemyMob.at(raised.getX(), raised.getY());
        atPlain.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP));
        atRaised.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP));
        this.spawn(atPlain, atRaised);

        plain.doTick(1);
        raised.doTick(1);

        assertThat(dragOn(atPlain)).isEqualTo(ObeliskSpec.DRAG_CAP);
        assertThat(dragOn(atRaised)).isEqualTo(0.9f);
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
    void gravityDazesAnEnemyOnceAVisitABeatAfterItWalksIn() {
        int beat = 20;
        ComposedTower<ObeliskTower> tower = this.obeliskThat(spec -> spec.withGravity(new GravitySpec(beat, 5)));
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(enemy);

        run(1, beat - 1, List.of(tower), enemy);
        long early = applied(enemy, EffectKind.DAZED);
        run(beat, 5 * beat, List.of(tower), enemy);
        long oneVisit = applied(enemy, EffectKind.DAZED);
        enemy.moveTo(tower.getX() + cells(3f), tower.getY());
        tower.doTick(5 * beat + 1);
        enemy.moveTo(tower.getX(), tower.getY());
        run(5 * beat + 2, 7 * beat, List.of(tower), enemy);

        assertThat(early).isZero();
        assertThat(oneVisit).isEqualTo(1);
        assertThat(applied(enemy, EffectKind.DAZED)).isEqualTo(2);
    }

    @Test
    void theSundialTurnsOnceHittingEveryVisibleEnemyItPassesOnceWithAStackOfToll() {
        ComposedTower<ObeliskTower> tower = this.obeliskWithSundial();
        List<FakeEnemyMob> around = IntStream.range(0, 4)
                .mapToObj(i -> FakeEnemyMob.at(tower.getX() + cells(2.5f) * Math.cos(i * Math.PI / 2),
                        tower.getY() + cells(2.5f) * Math.sin(i * Math.PI / 2)))
                .toList();
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(tower.getX() + cells(2f), tower.getY() + cells(1f));
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + cells(REACH_CELLS + 2f), tower.getY());
        List<EnemyMob> all = new ArrayList<>(around);
        all.add(hidden);
        all.add(far);
        this.spawn(all.toArray(EnemyMob[]::new));

        run(1, PERIOD - 1, List.of(tower));

        for (FakeEnemyMob enemy : around) {
            assertThat(hitsOf(enemy, Delivery.HIT)).hasSize(1);
            assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(1);
        }
        assertThat(hidden.hits()).isEmpty();
        assertThat(far.hits()).isEmpty();
    }

    @Test
    void theShadowTurnsAtOnceWhenAnEnemyComesInReachThenWaitsItsPeriod() {
        ComposedTower<ObeliskTower> tower = this.obeliskWithSundial();
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        this.spawn();
        run(1, 100, List.of(tower));
        this.spawn(enemy);

        run(101, 100 + PERIOD - 1, List.of(tower));
        boolean waiting = !tower.kind().isCastingShadow();
        int firstTurn = hitsOf(enemy, Delivery.HIT).size();
        run(100 + PERIOD, 101 + PERIOD + TURN, List.of(tower));

        assertThat(firstTurn).isEqualTo(1);
        assertThat(waiting).isTrue();
        assertThat(hitsOf(enemy, Delivery.HIT)).hasSize(2);
    }

    @Test
    void aTurnOfTheShadowStartsAtTheSameHeadingThoughTheLastWaveEndedMidTurn() {
        ComposedTower<ObeliskTower> tower = this.obeliskWithSundial();
        this.spawn(FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY()));
        tower.doTick(1);
        double first = tower.kind().shadowRadians(0);
        run(2, TURN / 3, List.of(tower));
        boolean cutMidTurn = tower.kind().isCastingShadow();

        tower.endWave();
        tower.readyForWave();
        tower.doTick(TURN);

        assertThat(cutMidTurn).isTrue();
        assertThat(tower.kind().isCastingShadow()).isTrue();
        assertThat(tower.kind().shadowRadians(0)).isCloseTo(first, within(1e-9));
    }

    @Test
    void theShadowsHitOnAnEnemyInTheFieldIsMultipliedByItsInFieldFactor() {
        ComposedTower<ObeliskTower> tower = this.obeliskThat(spec -> spec.withSundial(SUNDIAL.withInFieldFactor(3f)));
        FakeEnemyMob inside = FakeEnemyMob.at(tower.getX() + cells(0.5f), tower.getY());
        FakeEnemyMob outside = FakeEnemyMob.at(tower.getX() - cells(2.5f), tower.getY());
        this.spawn(inside, outside);

        run(1, TURN, List.of(tower));

        assertThat(hitsOf(inside, Delivery.HIT).getFirst().amount())
                .isEqualTo(3 * hitsOf(outside, Delivery.HIT).getFirst().amount());
    }

    @Test
    void aSundialOfShadowDamageHitsPastShields() {
        ComposedTower<ObeliskTower> tower = this.obeliskThat(spec -> spec.withSundial(SUNDIAL.asShadow()));
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        this.spawn(enemy);

        run(1, TURN, List.of(tower));

        assertThat(enemy.attackers()).filteredOn(attacker -> attacker.delivery() == Delivery.HIT)
                .singleElement().satisfies(attacker -> assertThat(attacker.piercesShields()).isTrue());
    }

    @Test
    void theKnellRingsOnceASecondWhileAnEnemyAtFullTollIsInsideHittingEveryoneInside() {
        ComposedTower<ObeliskTower> tower = this.obeliskThat(spec -> spec.withKnell(20f));
        FakeEnemyMob full = FakeEnemyMob.at(tower.getX(), tower.getY());
        full.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP));
        FakeEnemyMob fresh = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(full, fresh);

        run(1, 2 * SECOND, List.of(tower));

        assertThat(hitsOf(fresh, Delivery.HIT)).hasSize(2);
        assertThat(hitsOf(full, Delivery.HIT)).hasSize(2);
    }

    @Test
    void theKnellStaysSilentWhileNobodyInsideHasFullToll() {
        ComposedTower<ObeliskTower> tower = this.obeliskThat(spec -> spec.withKnell(20f));
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        enemy.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP - 1));
        this.spawn(enemy);

        run(1, 2 * SECOND, List.of(tower));

        assertThat(hitsOf(enemy, Delivery.HIT)).isEmpty();
    }

    @Test
    void aShadowHitIsRememberedWithItsPlace() {
        ComposedTower<ObeliskTower> tower = this.obeliskWithSundial();
        FakeEnemyMob east = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        FakeEnemyMob south = FakeEnemyMob.at(tower.getX(), tower.getY() + cells(2.5f));
        this.spawn(east, south);

        run(1, TURN, List.of(tower));
        List<ShadowHit> struck = tower.kind().shadowStrikes().recent();
        int lastStruck = struck.stream().mapToInt(ShadowHit::atTick).max().orElseThrow();
        this.spawn();
        run(TURN + 1, lastStruck + MomentMemory.TICKS, List.of(tower));

        assertThat(struck).extracting(ShadowHit::at)
                .containsExactlyInAnyOrder(new Vec2(east.getX(), east.getY()), new Vec2(south.getX(), south.getY()));
        assertThat(struck).allSatisfy(hit -> assertThat(hit.atTick()).isBetween(1, TURN));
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
