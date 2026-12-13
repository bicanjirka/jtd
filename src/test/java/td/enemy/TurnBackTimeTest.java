package td.enemy;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Time turned back for the whole board: where every enemy stands after it, its health, and who stands again. */
class TurnBackTimeTest {

    private static final int WINDOW = 20;
    private static final int TURN = 3 * WINDOW;
    private static final int REMEMBERED_SECONDS = 15;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    /** Listed after the enemies of the test, so each has walked as far as the keeper on the tick it turns time. */
    private DefinedEnemyMob keeper() {
        return this.keeper(WINDOW, TURN);
    }

    private DefinedEnemyMob keeper(int window, int turn) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("keeper").withAbilities(List.of(
                new Ability(AbilityTerm.TURN_BACK_TIME, new PeriodicTrigger(turn), TurnBackTimeAction.regular(window)))), Rank.BOSS);
    }

    private DefinedEnemyMob walker() {
        return EnemyFixtures.plainMob(this.world, 100, 7);
    }

    private double lane() {
        return EnemyFixtures.plainMob(WorldFixtures.newWorldOnStraightPath(), 1, 0).distanceToExit();
    }

    private List<DefinedEnemyMob> risen(DefinedEnemyMob... before) {
        List<DefinedEnemyMob> known = List.of(before);
        return Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(mob -> !known.contains(mob)).toList();
    }

    @Test
    void whatAnotherEnemyCallsOnTheTickTimeTurnsIsBornTheTickAfter() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("sign").withBaseSpeed(0f));
        this.keeper();
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new PeriodicTrigger(TURN), new SpawnEnemiesAction("sign", 1, false)))));
        EnemyFixtures.tickEnemies(this.world, 1, TURN);
        int asTimeTurned = this.world.enemies().calledBy(caller.id()).called();

        EnemyFixtures.tickEnemies(this.world, TURN + 1, TURN + 1);

        assertThat(asTimeTurned).isZero();
        assertThat(this.world.enemies().calledBy(caller.id()).called()).isEqualTo(1);
    }

    @Test
    void everyEnemyButTheCasterStandsWhereItStoodAsTheWindowBegan() {
        DefinedEnemyMob walker = this.walker();
        DefinedEnemyMob keeper = this.keeper();
        double startWalker = walker.distanceToExit();
        double startKeeper = keeper.distanceToExit();

        EnemyFixtures.tickEnemies(this.world, 1, TURN);

        assertThat(walker.distanceToExit()).isCloseTo(startWalker - walker.getSpeed() * (TURN - WINDOW), within());
        assertThat(keeper.distanceToExit()).isCloseTo(startKeeper - keeper.getSpeed() * TURN, within());
    }

    @Test
    void theCasterGetsBackTheHealthItHadButNotItsPlace() {
        DefinedEnemyMob keeper = this.keeper();
        double start = keeper.distanceToExit();
        int full = keeper.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - WINDOW / 2);
        keeper.doDamage(Damage.physical(full / 2));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(keeper.getHealth()).isEqualTo(full);
        assertThat(keeper.distanceToExit()).isCloseTo(start - keeper.getSpeed() * TURN, within());
    }

    @Test
    void aWoundedSurvivorGetsBackTheHealthItHadAsTheWindowBegan() {
        DefinedEnemyMob walker = this.walker();
        this.keeper();
        int full = walker.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 2 * WINDOW);
        walker.doDamage(Damage.physical(full / 4));
        EnemyFixtures.tickEnemies(this.world, TURN - 2 * WINDOW + 1, TURN - WINDOW / 2);
        walker.doDamage(Damage.physical(full / 2));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(walker.getHealth()).isEqualTo(full - full / 4);
    }

    @Test
    void anEliteWithAnAffixRisesAsOne() {
        EnemyDefinition affixed = EnemyFixtures.simpleDefinition("armored").withHealthAndPrice(100, 7)
                .withAffixes(List.of(StatAffix.ARMORED.at(AffixTier.II)), new AffixContext(Rank.ELITE, 1f));
        DefinedEnemyMob elite = EnemyFixtures.liveMob(this.world, affixed, Rank.ELITE);
        DefinedEnemyMob keeper = this.keeper();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - WINDOW / 2);
        elite.doDamage(Damage.physical(Integer.MAX_VALUE / 2));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(this.risen(elite, keeper)).singleElement().satisfies(body -> {
            assertThat(body.getRank()).isEqualTo(Rank.ELITE);
            assertThat(body.definition().affixes()).containsExactly(StatAffix.ARMORED.at(AffixTier.II));
        });
    }

    @Test
    void oneThatEnteredWithinTheWindowGoesBackToWhereItEnteredAndNoFurther() {
        EnemyDefinition late = EnemyFixtures.simpleDefinition("late");
        DefinedEnemyMob walker = new DefinedEnemyMob(late, this.world,
                SpawnParameters.afterTicks(TURN - WINDOW / 2.0, late.baseHealth(), late.price(), 1f, 1f, new Vec2(0, 0), 0),
                Rank.GRUNT);
        this.world.enemies().add(walker);
        this.keeper();
        double start = walker.distanceToExit();

        EnemyFixtures.tickEnemies(this.world, 1, TURN);

        assertThat(walker.distanceToExit()).isCloseTo(start, within());
    }

    @Test
    void anotherBossIsNeitherMovedNorHealed() {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss"), Rank.BOSS);
        this.keeper();
        double start = boss.distanceToExit();
        int full = boss.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 1);
        boss.doDamage(Damage.physical(full / 2));

        EnemyFixtures.tickEnemies(this.world, TURN, TURN);

        assertThat(boss.distanceToExit()).isCloseTo(start - boss.getSpeed() * TURN, within());
        assertThat(boss.getHealth()).isEqualTo(full - full / 2);
    }

    @Test
    void oneKilledWithinTheWindowStandsAgainWhereItStoodWithTheHealthItHadAndPaysNothing() {
        DefinedEnemyMob walker = this.walker();
        DefinedEnemyMob keeper = this.keeper();
        double start = walker.distanceToExit();
        int full = walker.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 2 * WINDOW);
        walker.doDamage(Damage.physical(full / 4));
        EnemyFixtures.tickEnemies(this.world, TURN - 2 * WINDOW + 1, TURN - WINDOW / 2);
        walker.doDamage(Damage.physical(full));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        List<DefinedEnemyMob> risen = this.risen(walker, keeper);
        assertThat(risen).singleElement().satisfies(body -> {
            assertThat(body.definition()).isEqualTo(walker.definition());
            assertThat(body.getHealth()).isEqualTo(full - full / 4);
            assertThat(body.distanceToExit()).isCloseTo(start - walker.getSpeed() * (TURN - WINDOW), within());
            assertThat(body.credits()).isZero();
            assertThat(body.score()).isZero();
            assertThat(body.callerMob()).contains(keeper);
        });
    }

    @Test
    void noneKilledBeforeTheWindowNorLeakedStandsAgainAndNoneTwice() {
        DefinedEnemyMob early = this.walker();
        DefinedEnemyMob leaker = this.walker();
        DefinedEnemyMob late = this.walker();
        DefinedEnemyMob keeper = this.keeper();
        DefinedEnemyMob otherKeeper = this.keeper();
        leaker.jumpToDistance(this.lane() - leaker.getSpeed() * (TURN - WINDOW / 2));
        EnemyFixtures.tickEnemies(this.world, 1, TURN - 2 * WINDOW);
        early.doDamage(Damage.physical(early.getHealth()));
        EnemyFixtures.tickEnemies(this.world, TURN - 2 * WINDOW + 1, TURN - WINDOW / 2);
        late.doDamage(Damage.physical(late.getHealth()));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(leaker.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(this.risen(early, leaker, late, keeper, otherKeeper)).singleElement()
                .satisfies(body -> assertThat(body.definition()).isEqualTo(late.definition()));
    }

    @Test
    void aTurnOfFifteenSecondsRaisesOneKilledJustInsideItWithTheHealthItHadAsItBeganAndNoneKilledBefore() {
        int window = Math.round(REMEMBERED_SECONDS * TickRate.TICKS_PER_SECOND);
        int turn = window + 2 * WINDOW;
        DefinedEnemyMob inside = this.walker();
        DefinedEnemyMob before = this.walker();
        DefinedEnemyMob keeper = this.keeper(window, turn);
        int full = inside.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, turn - window - WINDOW / 2);
        inside.doDamage(Damage.physical(full / 4));
        EnemyFixtures.tickEnemies(this.world, turn - window - WINDOW / 2 + 1, turn - window - WINDOW / 4);
        before.doDamage(Damage.physical(before.getHealth()));
        EnemyFixtures.tickEnemies(this.world, turn - window - WINDOW / 4 + 1, turn - window + WINDOW);
        inside.doDamage(Damage.physical(full));

        EnemyFixtures.tickEnemies(this.world, turn - window + WINDOW + 1, turn);

        assertThat(this.risen(inside, before, keeper)).singleElement().satisfies(body -> {
            assertThat(body.definition()).isEqualTo(inside.definition());
            assertThat(body.getHealth()).isEqualTo(full - full / 4);
        });
    }

    @Test
    void inDaylightATurnOfTimeReachesNobodyElse() {
        DefinedEnemyMob walker = this.walker();
        DefinedEnemyMob keeper = this.keeper();
        this.world.daylight().add(keeper.getX(), keeper.getY(), 1000f);
        double startWalker = walker.distanceToExit();
        TurnBackTimeAction turn = TurnBackTimeAction.regular(WINDOW);
        List<DefinedEnemyMob> foreseen = turn.othersTakenBack(keeper);

        EnemyFixtures.tickEnemies(this.world, 1, TURN);

        assertThat(foreseen).isEmpty();
        assertThat(walker.distanceToExit()).isCloseTo(startWalker - walker.getSpeed() * TURN, within());
    }

    @Test
    void aFarTurnReachesTheWholeBoardAndRaisesTheFallenThoughItsCasterStandsInDaylight() {
        DefinedEnemyMob walker = this.walker();
        DefinedEnemyMob fallen = this.walker();
        DefinedEnemyMob keeper = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("keeper").withAbilities(List.of(
                new Ability(AbilityTerm.TURN_BACK_THE_HOUR, new PeriodicTrigger(TURN),
                        TurnBackTimeAction.ofTheHour(WINDOW, PhaseTurn.Occasion.TIME_TURNED)))), Rank.BOSS);
        this.world.daylight().add(keeper.getX(), keeper.getY(), 1000f);
        double startWalker = walker.distanceToExit();
        EnemyFixtures.tickEnemies(this.world, 1, TURN - WINDOW / 2);
        fallen.doDamage(Damage.physical(fallen.getHealth()));

        EnemyFixtures.tickEnemies(this.world, TURN - WINDOW / 2 + 1, TURN);

        assertThat(walker.distanceToExit()).isCloseTo(startWalker - walker.getSpeed() * (TURN - WINDOW), within());
        assertThat(this.risen(walker, fallen, keeper)).singleElement()
                .satisfies(body -> assertThat(body.definition()).isEqualTo(fallen.definition()));
    }

    private static Offset<Double> within() {
        return Offset.offset(1e-3);
    }
}
