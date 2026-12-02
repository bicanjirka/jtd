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
import td.fixtures.UpgradePaths;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.tower.obelisk.ObeliskSpec;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.ShadowHit;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ObeliskTowerTest {

    private static final int SECOND = Math.round(TickRate.TICKS_PER_SECOND);

    private final GameWorld board = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);

    private ComposedTower<ObeliskTower> obeliskWith(String... nodes) {
        ComposedTower<ObeliskTower> tower = TowerFixtures.obelisk(this.board, 5, 5);
        UpgradePaths.buy(tower, this.board, nodes);
        return tower;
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
        ComposedTower<ObeliskTower> tower = this.obeliskWith();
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
        ComposedTower<ObeliskTower> tower = TowerFixtures.buffed(this.obeliskWith(), this.board, TowerModifiers.attackSpeed(1f));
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
        ComposedTower<ObeliskTower> tower = this.obeliskWith();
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
        ComposedTower<ObeliskTower> plain = this.obeliskWith();
        int pace = Math.round(plain.parts().published().stats().value(TowerStat.TOLL_PACE));
        ComposedTower<ObeliskTower> quick = TowerFixtures.buffed(TowerFixtures.obelisk(this.board, 12, 12), this.board,
                TowerModifiers.tollPace(-pace / 2));
        FakeEnemyMob enemy = FakeEnemyMob.at(quick.getX(), quick.getY());
        this.spawn(enemy);

        run(1, pace - pace / 2, List.of(quick), enemy);

        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(1);
    }

    @Test
    void twoFieldsOverAnEnemyBuildOneTollNotTwo() {
        ComposedTower<ObeliskTower> first = this.obeliskWith();
        ComposedTower<ObeliskTower> second = TowerFixtures.obelisk(this.board, 5, 5);
        FakeEnemyMob enemy = FakeEnemyMob.at(first.getX(), first.getY());
        this.spawn(enemy);
        int pace = Math.round(first.parts().published().stats().value(TowerStat.TOLL_PACE));

        run(1, pace, List.of(first, second), enemy);

        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(1);
    }

    @Test
    void deepTollBuildsTollPastAPlainFieldsCap() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Deep Toll");
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(enemy);
        int pace = Math.round(tower.parts().published().stats().value(TowerStat.TOLL_PACE));

        run(1, pace * (ObeliskSpec.deepestToll() + 2), List.of(tower), enemy);

        assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(ObeliskSpec.deepestToll());
    }

    @Test
    void theDragDeepensByItsShareForEveryStackOfToll() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith();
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
    void theDragStopsAtTheFieldsCapAndBurdenLetsItGoDeeper() {
        ComposedTower<ObeliskTower> plain = TowerFixtures.buffed(this.obeliskWith(), this.board, TowerModifiers.dragPerToll(1f));
        ComposedTower<ObeliskTower> burden = TowerFixtures.buffed(TowerFixtures.obelisk(this.board, 12, 12), this.board,
                TowerModifiers.dragPerToll(1f));
        UpgradePaths.buy(burden, this.board, "Burden");
        FakeEnemyMob atPlain = FakeEnemyMob.at(plain.getX(), plain.getY());
        FakeEnemyMob atBurden = FakeEnemyMob.at(burden.getX(), burden.getY());
        atPlain.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP));
        atBurden.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP));
        this.spawn(atPlain, atBurden);

        plain.doTick(1);
        burden.doTick(1);

        assertThat(dragOn(atPlain)).isEqualTo(ObeliskSpec.DRAG_CAP);
        assertThat(dragOn(atBurden)).isGreaterThan(ObeliskSpec.DRAG_CAP).isLessThan(1f);
    }

    @Test
    void wardSilencesEveryEnemyInsideAndNoOther() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Ward");
        FakeEnemyMob inside = FakeEnemyMob.at(tower.getX(), tower.getY());
        FakeEnemyMob outside = FakeEnemyMob.at(tower.getX() + cells(3f), tower.getY());
        this.spawn(inside, outside);

        tower.doTick(1);

        assertThat(inside.hasEffect(EffectKind.SILENCED)).isTrue();
        assertThat(outside.hasEffect(EffectKind.SILENCED)).isFalse();
    }

    @Test
    void gravityDazesAnEnemyOnceAVisitABeatAfterItWalksIn() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Gravity");
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(enemy);

        run(1, 10, List.of(tower), enemy);
        long early = applied(enemy, EffectKind.DAZED);
        run(11, 100, List.of(tower), enemy);
        long oneVisit = applied(enemy, EffectKind.DAZED);
        enemy.moveTo(tower.getX() + cells(3f), tower.getY());
        tower.doTick(101);
        enemy.moveTo(tower.getX(), tower.getY());
        run(102, 200, List.of(tower), enemy);

        assertThat(early).isZero();
        assertThat(oneVisit).isEqualTo(1);
        assertThat(applied(enemy, EffectKind.DAZED)).isEqualTo(2);
    }

    @Test
    void theSundialTurnsOnceHittingEveryVisibleEnemyItPassesOnceWithAStackOfToll() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Sundial");
        List<FakeEnemyMob> around = IntStream.range(0, 4)
                .mapToObj(i -> FakeEnemyMob.at(tower.getX() + cells(2.5f) * Math.cos(i * Math.PI / 2),
                        tower.getY() + cells(2.5f) * Math.sin(i * Math.PI / 2)))
                .toList();
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(tower.getX() + cells(2f), tower.getY() + cells(1f));
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + cells(6f), tower.getY());
        List<EnemyMob> all = new ArrayList<>(around);
        all.add(hidden);
        all.add(far);
        this.spawn(all.toArray(EnemyMob[]::new));

        run(1, 2 * SECOND, List.of(tower));

        for (FakeEnemyMob enemy : around) {
            assertThat(hitsOf(enemy, Delivery.HIT)).hasSize(1);
            assertThat(enemy.effectStacks(EffectKind.TOLL)).isEqualTo(1);
        }
        assertThat(hidden.hits()).isEmpty();
        assertThat(far.hits()).isEmpty();
    }

    @Test
    void theShadowTurnsAtOnceWhenAnEnemyComesInReachThenWaitsItsPeriod() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Sundial");
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        this.spawn();
        run(1, 100, List.of(tower));
        this.spawn(enemy);

        run(101, 101 + 2 * SECOND, List.of(tower));
        boolean waiting = !tower.kind().isCastingShadow();
        int firstTurn = hitsOf(enemy, Delivery.HIT).size();
        run(102 + 2 * SECOND, 101 + 4 * SECOND, List.of(tower));

        assertThat(firstTurn).isEqualTo(1);
        assertThat(waiting).isTrue();
        assertThat(hitsOf(enemy, Delivery.HIT)).hasSize(2);
    }

    @Test
    void aTurnOfTheShadowStartsAtTheSameHeadingThoughTheLastWaveEndedMidTurn() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Sundial");
        this.spawn(FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY()));
        tower.doTick(1);
        double first = tower.kind().shadowRadians(0);
        run(2, SECOND / 3, List.of(tower));
        boolean cutMidTurn = tower.kind().isCastingShadow();

        tower.endWave();
        tower.readyForWave();
        tower.doTick(SECOND);

        assertThat(cutMidTurn).isTrue();
        assertThat(tower.kind().isCastingShadow()).isTrue();
        assertThat(tower.kind().shadowRadians(0)).isCloseTo(first, within(1e-9));
    }

    @Test
    void umbraDoublesTheShadowsHitOnAnEnemyInTheField() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Sundial", "Umbra");
        FakeEnemyMob inside = FakeEnemyMob.at(tower.getX() + cells(0.5f), tower.getY());
        FakeEnemyMob outside = FakeEnemyMob.at(tower.getX() - cells(2.5f), tower.getY());
        this.spawn(inside, outside);

        run(1, SECOND, List.of(tower));

        assertThat(hitsOf(inside, Delivery.HIT).getFirst().amount())
                .isEqualTo(2 * hitsOf(outside, Delivery.HIT).getFirst().amount());
    }

    @Test
    void deepShadowsHitGoesPastShields() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Sundial", "Deep Shadow");
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        this.spawn(enemy);

        run(1, SECOND, List.of(tower));

        assertThat(enemy.attackers()).filteredOn(attacker -> attacker.delivery() == Delivery.HIT)
                .singleElement().satisfies(attacker -> assertThat(attacker.piercesShields()).isTrue());
    }

    @Test
    void knellRingsOnceASecondWhileAnEnemyAtFullTollIsInsideHittingEveryoneInside() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Knell");
        FakeEnemyMob full = FakeEnemyMob.at(tower.getX(), tower.getY());
        full.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP));
        FakeEnemyMob fresh = FakeEnemyMob.at(tower.getX(), tower.getY());
        this.spawn(full, fresh);

        run(1, 2 * SECOND, List.of(tower));

        assertThat(hitsOf(fresh, Delivery.HIT)).hasSize(2);
        assertThat(hitsOf(full, Delivery.HIT)).hasSize(2);
    }

    @Test
    void knellStaysSilentWhileNobodyInsideHasFullToll() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Knell");
        FakeEnemyMob enemy = FakeEnemyMob.at(tower.getX(), tower.getY());
        enemy.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP - 1));
        this.spawn(enemy);

        run(1, 2 * SECOND, List.of(tower));

        assertThat(hitsOf(enemy, Delivery.HIT)).isEmpty();
    }

    @Test
    void aShadowHitIsRememberedWithItsPlace() {
        ComposedTower<ObeliskTower> tower = this.obeliskWith("Sundial");
        FakeEnemyMob east = FakeEnemyMob.at(tower.getX() + cells(2.5f), tower.getY());
        FakeEnemyMob south = FakeEnemyMob.at(tower.getX(), tower.getY() + cells(2.5f));
        this.spawn(east, south);

        run(1, SECOND, List.of(tower));
        List<ShadowHit> struck = tower.kind().shadowStrikes().recent();
        int lastStruck = struck.stream().mapToInt(ShadowHit::atTick).max().orElseThrow();
        this.spawn();
        run(SECOND + 1, lastStruck + MomentMemory.TICKS, List.of(tower));

        assertThat(struck).extracting(ShadowHit::at)
                .containsExactlyInAnyOrder(new Vec2(east.getX(), east.getY()), new Vec2(south.getX(), south.getY()));
        assertThat(struck).allSatisfy(hit -> assertThat(hit.atTick()).isBetween(1, SECOND));
        assertThat(tower.kind().shadowStrikes().recent()).isEmpty();
    }

    @Test
    void itHoldsPastThePlainTollOnlyWithDeepToll() {
        ComposedTower<ObeliskTower> plain = this.obeliskWith();
        ComposedTower<ObeliskTower> deep = TowerFixtures.obelisk(this.board, 15, 15);
        UpgradePaths.buy(deep, this.board, "Deep Toll");
        FakeEnemyMob pastPlain = FakeEnemyMob.at(plain.getX(), plain.getY());
        pastPlain.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP + 1));
        FakeEnemyMob pastDeep = FakeEnemyMob.at(deep.getX(), deep.getY());
        pastDeep.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP + 1));
        this.spawn(pastPlain, pastDeep);

        plain.doTick(1);
        deep.doTick(1);
        boolean deepHeldPast = deep.kind().holdsPastPlainToll();
        FakeEnemyMob atPlainCap = FakeEnemyMob.at(deep.getX(), deep.getY());
        atPlainCap.applyEffect(Effect.toll(ObeliskSpec.TOLL_CAP));
        this.spawn(atPlainCap);
        deep.doTick(2);

        assertThat(plain.kind().holdsPastPlainToll()).isFalse();
        assertThat(deepHeldPast).isTrue();
        assertThat(deep.kind().holdsPastPlainToll()).isFalse();
    }
}
